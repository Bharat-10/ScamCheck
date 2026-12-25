"""Compares models on the same campaign split, then exports the chosen one for Java.

Run: python prepare.py && python train.py
"""
import json
from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import average_precision_score, brier_score_loss, precision_recall_fscore_support
from sklearn.model_selection import train_test_split
from sklearn.naive_bayes import ComplementNB
from sklearn.pipeline import make_pipeline
from sklearn.svm import LinearSVC
from sklearn.calibration import CalibratedClassifierCV

from text import features, words

HERE = Path(__file__).parent
DATA = HERE / "data/processed/messages.csv"
MODEL = HERE.parent / "backend/src/main/resources/model.tsv"
SAMPLES = HERE.parent / "backend/src/test/resources/model_samples.tsv"
FALSE_ALARM_LIMIT = 0.01
SEED = 42
CHOSEN = "logistic, words"  # simplest one level with the best, and its weights can be explained


def pairs(text):
    w = words(text)
    return w + [a + " " + b for a, b in zip(w, w[1:])]


def tfidf(analyzer):
    return TfidfVectorizer(analyzer=analyzer, min_df=3, max_features=30000, sublinear_tf=True)


def logistic(c=10):
    return LogisticRegression(C=c, class_weight="balanced", max_iter=3000)


MODELS = {
    "naive bayes, words": lambda: make_pipeline(tfidf(pairs), ComplementNB()),
    "linear svm, words": lambda: make_pipeline(tfidf(pairs), CalibratedClassifierCV(LinearSVC(class_weight="balanced"), cv=3)),
    "logistic, words": lambda: make_pipeline(tfidf(pairs), logistic()),
    "logistic, words + letters": lambda: make_pipeline(tfidf(features), logistic()),
}


def threshold(y, p):
    """Lowest cut-off that keeps false alarms within the limit on the validation set."""
    normal = np.sort(p[y == 0])
    return float(np.nextafter(normal[int(np.ceil(len(normal) * (1 - FALSE_ALARM_LIMIT))) - 1], 1))


def interval(d, p, cut, rounds=500):
    """95% range for F1, resampling whole campaigns because copies are not independent."""
    rng = np.random.default_rng(SEED)
    groups = [g.to_numpy() for g in pd.Series(np.arange(len(d))).groupby(d.campaign.to_numpy()).groups.values()]
    y = d.label.to_numpy()
    out = []
    for _ in range(rounds):
        i = np.concatenate([groups[k] for k in rng.integers(0, len(groups), len(groups))])
        out.append(precision_recall_fscore_support(y[i], p[i] >= cut, average="binary", zero_division=0)[2])
    return [round(float(v), 3) for v in np.percentile(out, [2.5, 97.5])]


def score(d, p, cut):
    y = d.label.to_numpy()
    pr, rc, f1, _ = precision_recall_fscore_support(y, p >= cut, average="binary", zero_division=0)
    return dict(f1=round(f1, 3), f1_range=interval(d, p, cut), precision=round(pr, 3), recall=round(rc, 3),
                false_alarm_rate=round(float((p[y == 0] >= cut).mean()), 4),
                pr_auc=round(average_precision_score(y, p), 3), brier=round(brier_score_loss(y, p), 4))


def by_source(d, p, cut):
    return {s: dict(n=len(g), flagged=round(float((p[d.source.to_numpy() == s] >= cut).mean()), 3))
            for s, g in d.groupby("source")}


def main():
    d = pd.read_csv(DATA)
    train, val, test = (d[d.split == s].reset_index(drop=True) for s in ("train", "val", "test"))
    report = {"campaign_split": {}}

    fitted = {}
    for name, build in MODELS.items():
        m = build().fit(train.text, train.label)
        cut = threshold(val.label.to_numpy(), m.predict_proba(val.text)[:, 1])
        val_f1 = precision_recall_fscore_support(val.label, m.predict_proba(val.text)[:, 1] >= cut, average="binary")[2]
        fitted[name] = (m, cut, val_f1)
        report["campaign_split"][name] = {"val_f1": round(val_f1, 3), **score(test, m.predict_proba(test.text)[:, 1], cut)}

    # the same model on a careless random split, to show how much copies inflate the score
    pool = d[~d.source.str.contains("synthetic")]
    tr, te = train_test_split(pool, test_size=0.2, random_state=SEED, stratify=pool.label)
    m = MODELS[CHOSEN]().fit(tr.text, tr.label)
    p = m.predict_proba(te.text)[:, 1]
    report["random_split_same_model"] = score(te.reset_index(drop=True), p, 0.5)
    m, cut, _ = fitted[CHOSEN]
    report["campaign_split_at_0.5"] = score(test, m.predict_proba(test.text)[:, 1], 0.5)

    best = max(fitted, key=lambda k: fitted[k][2])
    report["best_on_validation"] = best
    p = m.predict_proba(test.text)[:, 1]
    report["exported"] = dict(model=CHOSEN, cut=round(cut, 4), by_source=by_source(test, p, cut))

    # hand-written Indian messages, never used for training
    ch = pd.read_csv(HERE / "data/challenge.csv")
    ch["label"] = (ch.label == "scam").astype(int)
    q = m.predict_proba(ch.text)[:, 1]
    report["challenge_hand_written"] = dict(n=len(ch), caught=round(float((q[ch.label == 1] >= cut).mean()), 3),
                                            false_alarms=round(float((q[ch.label == 0] >= cut).mean()), 3))
    syn = d[d.split == "synthetic"].reset_index(drop=True)
    report["synthetic_check"] = score(syn, m.predict_proba(syn.text)[:, 1], cut)

    # the same model without any synthetic training messages
    plain = train[~train.source.str.contains("synthetic")]
    m2 = MODELS[CHOSEN]().fit(plain.text, plain.label)
    cut2 = threshold(val.label.to_numpy(), m2.predict_proba(val.text)[:, 1])
    q = m2.predict_proba(ch.text)[:, 1]
    report["challenge_without_synthetic"] = dict(caught=round(float((q[ch.label == 1] >= cut2).mean()), 3),
                                                   false_alarms=round(float((q[ch.label == 0] >= cut2).mean()), 3))

    report["without_synthetic"] = score(test, m2.predict_proba(test.text)[:, 1], cut2)
    report["synthetic_check_without_synthetic"] = score(syn, m2.predict_proba(syn.text)[:, 1], cut2)

    vec, clf = m[0], m[1]
    with open(MODEL, "w", encoding="utf-8", newline="\n") as f:
        f.write(f"{clf.intercept_[0]:.6f}\t{cut:.6f}\n")
        for term, i in sorted(vec.vocabulary_.items()):
            f.write(f"{term}\t{vec.idf_[i]:.5f}\t{clf.coef_[0][i]:.5f}\n")
    keep = pd.concat([ch.text[::6], test.text[:20]])
    keep = keep[~keep.str.contains(r"[\t\n\r]")]
    with open(SAMPLES, "w", encoding="utf-8", newline="\n") as f:
        for t, v in zip(keep, m.predict_proba(keep)[:, 1]):
            f.write(f"{v:.6f}\t{t}\n")

    test.assign(p=p.round(4)).to_csv(HERE / "data/processed/test_scores.csv", index=False)
    (HERE / "reports").mkdir(exist_ok=True)
    (HERE / "reports/results.json").write_text(json.dumps(report, indent=2))
    print(json.dumps(report, indent=1))


if __name__ == "__main__":
    main()
