# ScamCheck

Paste an SMS or WhatsApp message, or add a screenshot, and find out if it looks like a scam.
ScamCheck gives a risk score, marks the risky parts, explains them in English or Hindi, and says what to do next.

**Try it: https://scamcheck-mpff.onrender.com** (on a free server, so the first visit can take about a minute)

Built for people in India, where many scams come as fake KYC, UPI refund, courier and job messages.

![Result page](docs/result.png)

## How it works

```
message ──> rules and link checks ──┐
        └─> trained model ──────────┴─> score 0-100 ──> explanation
```

1. **Rules** look for known tricks, like a UPI PIN to "receive" money or a link that pretends to be a bank.
   Each hit is highlighted in the message.
2. **A trained model** (TF-IDF and logistic regression) scores the wording. It catches scams the rules have not seen.
   The words that pushed its score up the most are underlined, so you can see why.
3. Both go into one score. From 35 it is "be careful", from 65 it is "likely a scam".
   The model alone can never push a message to "likely a scam".
4. **An LLM on Groq** explains the result in simple words. It runs after the score is final and cannot change it.
   If Groq is down, fixed text is used.

Screenshots are read in the browser with Tesseract, so the picture never leaves the device.
Messages are not saved or logged. Phone numbers and UPI IDs are hidden before anything goes to Groq.

## Results

Tested on 1,817 real messages the model never saw. The cut-off was picked on a separate validation set.

| Model | F1 | Precision | Recall | False alarms |
|---|---|---|---|---|
| Naive Bayes | 0.897 | 0.954 | 0.846 | 2.2% |
| Linear SVM | 0.907 | 0.973 | 0.849 | 1.3% |
| **Logistic regression** (used) | **0.908** | 0.970 | 0.854 | 1.4% |
| Logistic regression + letter pieces | 0.899 | 0.957 | 0.847 | 2.0% |
| MuRIL, fine-tuned (mean of 3 runs) | 0.911 | 0.972 | 0.856 | 1.3% |

[MuRIL](https://huggingface.co/google/muril-base-cased) is a BERT trained on Indian languages. The 95% range for
logistic regression's F1 is 0.888 to 0.929, so MuRIL's lead of 0.003 means nothing. It was better on shop ads
(4% wrongly flagged against 8%) and worse on AI-written genuine alerts (14% against 10%). I kept logistic
regression: the file is 339 KB against 953 MB, and it runs in plain Java without a GPU.

What mattered more than the model:

- **Splitting by campaign.** Scam messages are copied a lot. One SBI KYC text appeared 1,783 times. Near copies are
  grouped and a group is never in both training and test. With a normal random split F1 looks like 0.95.
- **Removing a leak.** The scam dataset hides details with tags like `<URL>`, and normal messages have none.
  Left in, the model could learn the tags instead of the scams.
- **Genuine alerts.** There is no open set of real Indian bank and OTP messages. Without them the model thought
  most were scams. Training on AI-written ones cut false alarms on held-out AI-written alerts from 77% to 10%.
  Real scams caught in India went down from 84% to 80%.
- **Rules are not enough.** On the same test set the rules alone caught 12% of scams. 439 of the scams that the full
  system caught had no rule hit, which is why the page also shows the model's top words.

## Limits

- About 1 in 5 real Indian scams in the test set was missed. A low score does not mean a message is safe.
- The test has only 103 real Indian scams, so that number is rough.
- Bank alerts were only checked with written examples, not real ones. On 60 of my own, 20% were wrongly flagged.
- Most scam data is in English, so Hindi and Hinglish may be weaker.

## Run it

Needs Java 21+, Maven and Node 22+. The Groq key is optional.

```
cd backend
set GROQ_API_KEY=your_key        (export GROQ_API_KEY=your_key on Mac or Linux)
mvn spring-boot:run
```

```
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. Backend tests: `mvn test`

To run both from one address, like the online version:

```
docker build -t scamcheck .
docker run -p 8080:8080 -e GROQ_API_KEY=your_key scamcheck
```

To train the model again, get the files listed in [ml/data/README.md](ml/data/README.md), then:

```
cd ml
pip install -r requirements.txt
python prepare.py
python train.py
```

`train.py` writes the model into the backend. A Java test checks that both sides give the same scores.
The MuRIL run is in [ml/muril.ipynb](ml/muril.ipynb) and needs a GPU. I ran it on Kaggle.

## Folders

- `backend/` Spring Boot API, rules, link checks and the model in Java
- `frontend/` React page
- `ml/` data preparation, training and results

## Data

Scam messages are from "Fishing for Smishing" (ACM IMC 2025). Normal ones are from the SMS Spam Collection and an
Indian SMS set. Links and licences are in [ml/data/README.md](ml/data/README.md).

If you lost money to a scam in India, call **1930** or report it at [cybercrime.gov.in](https://cybercrime.gov.in).
