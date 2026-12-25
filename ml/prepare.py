"""Builds one labelled table from the raw files and splits it by campaign.

Run: python prepare.py
"""
import random
import re
from pathlib import Path

import numpy as np
import pandas as pd
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.model_selection import GroupShuffleSplit
from sklearn.neighbors import NearestNeighbors

from text import remove_tags, words

RAW = Path(__file__).parent / "data/raw"
OUT = Path(__file__).parent / "data/processed/messages.csv"
SEED = 42
SAME_CAMPAIGN = 0.6  # cosine similarity
MAX_COPIES = {"train": 20, "val": 3, "test": 3}  # one SBI KYC scam alone had 1,783 copies


def imc():
    d = pd.read_csv(RAW / "imc25_smishing.csv")
    d = d[~d.scam_type.isin(["spam", "wrong number"])]
    india = d[(d.original_network_country == "IND") & d.language.isin(["English", "Hindi"]) | (d.language == "Hindi")]
    abroad = d[(d.language == "English") & (d.original_network_country != "IND")].sample(4000, random_state=SEED)
    return pd.concat([
        pd.DataFrame(dict(text=india.text, label=1, source="scam_india")),
        pd.DataFrame(dict(text=abroad.text, label=1, source="scam_abroad"))])


def uci():
    d = pd.read_csv(RAW / "uci_sms.tsv", sep="\t", names=["label", "text"], quoting=3)
    # only the normal ones. The spam there is mostly old UK ringtone ads
    return pd.DataFrame(dict(text=d[d.label == "ham"].text, label=0, source="chat_uk"))


def india():
    d = pd.read_csv(RAW / "india_sms.csv")
    ham = d[d.Label == "ham"].Msg
    # shop and telecom ads are annoying but not scams, so they are the hard "not scam" cases
    ads = d[d.Label == "spam"].Msg
    shady = r"rummy|earn|winn|\bwon\b|crore|lakh|loan|withdraw|wallet|bonus|casino|bet|invest|wa\.me|job|kyc"
    ads = ads[~ads.str.contains(shady, case=False, regex=True)]
    return pd.concat([pd.DataFrame(dict(text=ham, label=0, source="chat_india")),
                      pd.DataFrame(dict(text=ads, label=0, source="ads_india"))])


def bank_alerts(n=700):
    """Made-up genuine alerts. No open dataset has these, and without them the model
    learns that any message about a bank is a scam. Used for training only."""
    r = random.Random(SEED)
    bank = lambda: r.choice(["SBI", "HDFC Bank", "ICICI Bank", "Axis Bank", "Kotak Bank", "PNB", "BOB", "Canara Bank"])
    amt = lambda: r.choice(["Rs {}", "Rs.{}.00", "INR {}"]).format(f"{r.randint(20, 60000):,}")
    acc = lambda: r.choice(["A/c XX{}", "a/c *{}", "account ending {}"]).format(r.randint(1000, 9999))
    day = lambda: f"{r.randint(1, 28):02d}-{r.randint(1, 12):02d}-26"
    shop = lambda: r.choice(["AMAZON", "SWIGGY", "ZOMATO", "IRCTC", "RELIANCE FRESH", "UBER", "DMART"])
    make = [
        lambda: f"{amt()} debited from {acc()} on {day()} to {shop()}. Not you? Call {r.randint(1800000000, 1800999999)} -{bank()}",
        lambda: f"Dear Customer, your {acc()} is credited with {amt()} on {day()} by NEFT. Avl Bal {amt()} -{bank()}",
        lambda: f"{r.randint(100000, 999999)} is your OTP for {amt()} at {shop()}. Do not share it with anyone. -{bank()}",
        lambda: f"Your {bank()} credit card statement is ready. Total due {amt()}, due date {day()}. Pay through the bank app.",
        lambda: f"{bank()}: KYC for your account has been updated successfully on {day()}. No action is needed.",
        lambda: f"Dear Customer, your {bank()} account statement for the last month has been sent to your registered email.",
        lambda: f"UPI payment of {amt()} to {shop()} was successful. UPI Ref {r.randint(10**11, 10**12)}. -{bank()}",
        lambda: f"Alert: {bank()} never asks for your OTP, PIN or CVV. Do not share them with anyone.",
        lambda: f"Your electricity bill of {amt()} for this month is due on {day()}. Please pay on time. Ignore if paid.",
        lambda: f"Your electricity bill payment of {amt()} was received on {day()}. Thank you.",
        lambda: f"Your SIM KYC is complete and your number is active. Welcome to {r.choice(['Jio', 'Airtel', 'Vi', 'BSNL'])}.",
        lambda: f"Your EMI of {amt()} for loan {acc()} is due on {day()}. Keep enough balance. -{bank()}",
        lambda: f"{amt()} withdrawn from ATM on {day()} from {acc()}. If not done by you, call {r.randint(1800000000, 1800999999)} -{bank()}",
        lambda: f"Aapke {acc()} mein {amt()} jama hue hain. Balance {amt()} -{bank()}",
        lambda: f"Your debit card ending {r.randint(1000, 9999)} has been dispatched and will reach you in 5 days. -{bank()}",
        lambda: f"PAN is successfully linked with your {acc()}. No further action is required. -{bank()}",
    ]
    return pd.DataFrame(dict(text=[r.choice(make)() for _ in range(n)], label=0, source="alerts_synthetic"))


def audited():
    """AI-written Indian messages with checked labels. Has the genuine bank, courier and bill
    alerts that the real data lacks. Never mixed into the real test set."""
    d = pd.read_csv(RAW / "synthetic_audited.csv")
    return pd.DataFrame(dict(text=d.text, label=(d.label == "scam").astype(int), source="audited_synthetic"))


def add_audited(real):
    """80% goes to training, 20% is kept as a separate check ("synthetic" split)."""
    d = clean(audited())
    d = d[~d.key.isin(real.key)].reset_index(drop=True)
    held = real[real.split != "train"]
    vec = TfidfVectorizer(analyzer="char_wb", ngram_range=(3, 5), sublinear_tf=True, min_df=2)
    x = vec.fit_transform(pd.concat([held.key, d.key]))
    near = (x[len(held):] @ x[:len(held)].T).max(axis=1).toarray().ravel()
    d = d[near < SAME_CAMPAIGN].reset_index(drop=True)
    d["campaign"] = campaigns(d.key) + real.campaign.max() + 1
    d["split"] = "train"
    _, check = next(GroupShuffleSplit(1, test_size=0.2, random_state=SEED).split(d, groups=d.campaign))
    d.loc[check, "split"] = "synthetic"
    return pd.concat([real, d], ignore_index=True)


def clean(d):
    d = d.dropna(subset=["text"]).copy()
    d["text"] = d.text.map(remove_tags)
    d["key"] = d.text.map(lambda t: " ".join(words(t)))
    d = d[d.key.str.split().str.len() >= 4]
    return d.drop_duplicates("key").reset_index(drop=True)


def campaigns(texts):
    """Same group for messages that are nearly copies of each other."""
    x = TfidfVectorizer(analyzer="char_wb", ngram_range=(3, 5), sublinear_tf=True, min_df=2).fit_transform(texts)
    near = NearestNeighbors(n_neighbors=15, metric="cosine").fit(x)
    dist, idx = near.kneighbors(x)
    row = np.repeat(np.arange(len(texts)), idx.shape[1])
    keep = dist.ravel() <= 1 - SAME_CAMPAIGN
    graph = coo_matrix((np.ones(keep.sum()), (row[keep], idx.ravel()[keep])), shape=(len(texts),) * 2)
    return connected_components(graph, directed=False)[1]


def main():
    d = clean(pd.concat([imc(), uci(), india(), bank_alerts()], ignore_index=True))
    d["campaign"] = campaigns(d.key)

    d["split"] = "train"
    rest, test = next(GroupShuffleSplit(1, test_size=0.2, random_state=SEED).split(d, groups=d.campaign))
    d.loc[test, "split"] = "test"
    part = d.loc[rest]
    _, val = next(GroupShuffleSplit(1, test_size=0.15, random_state=SEED).split(part, groups=part.campaign))
    d.loc[part.index[val], "split"] = "val"
    d = d[~((d.source == "alerts_synthetic") & (d.split != "train"))]

    # chats are not copies of each other, only cap the scams
    order = d.sample(frac=1, random_state=SEED)
    nth = order.groupby("campaign").cumcount().reindex(d.index)
    d = d[(d.label == 0) | (nth < d.split.map(MAX_COPIES))]
    d = add_audited(d)

    OUT.parent.mkdir(parents=True, exist_ok=True)
    d[["text", "label", "source", "campaign", "split"]].to_csv(OUT, index=False)
    print(pd.crosstab([d.label, d.source], d.split, margins=True))
    big = d[d.label == 1].campaign.value_counts()
    print("scam campaigns:", len(big), "biggest:", big.head(5).tolist())


if __name__ == "__main__":
    main()
