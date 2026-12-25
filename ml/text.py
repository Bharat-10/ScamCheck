"""Cleaning and tokenizing. Keep in sync with Tokenizer.java."""
import re

# the IMC data has tags like <URL> where details were hidden. They only appear in scams,
# so they must not reach the model
URL_TAG = re.compile(r"<URL>")
NUMBER_TAG = re.compile(r"<(?:PHONE_NUMBER|US_[A-Z_]+|UK_NHS|IP_ADDRESS|MEDICAL_LICENSE|CREDIT_CARD|IBAN_CODE)>")
OTHER_TAG = re.compile(r"<[A-Z_]+>")
URL = re.compile(r"(?:https?://|www\.)\S+|\b[a-z0-9-]+(?:\.[a-z0-9-]+)*\.[a-z]{2,}/\S*")
DIGITS = re.compile(r"[0-9]+")
TOKEN = re.compile(r"[a-z0-9\u0900-\u097f]+")


def remove_tags(text):
    text = URL_TAG.sub(" http://x ", text)
    text = NUMBER_TAG.sub(" 0 ", text)
    return " ".join(OTHER_TAG.sub(" ", text).split())


def words(text):
    text = URL.sub(" urltoken ", text.lower())
    return TOKEN.findall(DIGITS.sub("0", text))


def features(text):
    """Words, word pairs, and 3-4 letter pieces. The pieces help with tricks like 'bl0cked'."""
    w = words(text)
    out = w + [a + " " + b for a, b in zip(w, w[1:])]
    for word in w:
        padded = "_" + word + "_"
        for n in (3, 4):
            out += ["#" + padded[i:i + n] for i in range(len(padded) - n + 1)]
    return out
