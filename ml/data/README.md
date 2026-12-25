# Data

The raw files are not in this repo because they contain phone numbers and live scam links.
Download them into `raw/` with these names:

| Save as | Get it from | Licence |
|---|---|---|
| imc25_smishing.csv | `dataset/final_dataset_output.csv` in [Smishing-Dataset-IMC25](https://github.com/reportsmishing/Smishing-Dataset-IMC25), from "Fishing for Smishing" (Agarwal, Papasavva, Suarez-Tangil, Vasek, ACM IMC 2025) | CC BY 4.0 |
| uci_sms.tsv | `SMSSpamCollection` in the [SMS Spam Collection](https://archive.ics.uci.edu/dataset/228/sms+spam+collection) (Almeida, Hidalgo) | CC BY 4.0 |
| india_sms.csv | `dataset/spam_ham_india.csv` in [india-spam-sms-classification](https://github.com/junioralive/india-spam-sms-classification) | MIT |
| synthetic_audited.csv | `data/synthetic_audited.csv` in [indian-scam-sms-synthetic-audited](https://huggingface.co/datasets/Ridham115/indian-scam-sms-synthetic-audited). Its generator providers' terms may also apply | CC BY 4.0 |

How each one is used:

- **imc25_smishing**: scam messages reported by the public. Some look genuine, so a perfect score is not possible.
- **uci_sms**: only the normal messages.
- **india_sms**: normal messages and shop ads. Shady ads are left out.
- **synthetic_audited**: AI-written scam and genuine messages. 80% is for training and 20% is a separate check.
  It is never counted in the main test score.

`challenge.csv` has 120 Indian messages written by hand. The model was never trained on them, but the rules were
tuned on them. The bank alerts in `prepare.py` are made up and used for training only.
