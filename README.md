# Naive Bayes Classifier in Pure Java

A from-scratch implementation of a discrete **Naive Bayes classifier** built in pure Java (zero external libraries) as part of the **Algorithms and Computational Modeling (AMC)** course at **Instituto Superior Técnico (IST), 2026/27**.
**Grade:** 

The project separates model training (`Aprende`) from inference (`Classifica`) through a custom sparse serialization format (`.nb`), uses log-space arithmetic with **Log-Sum-Exp** normalization to prevent numerical underflow, and implements an exact $\Theta(mnk)$ **Leave-One-Out (LOO)** cross-validation algorithm.

---

## Key Features

- **From-Scratch Probabilistic Model:** Pure Java implementation using primitive arrays, `ArrayList`, `TreeSet`, and `Arrays.binarySearch`—no ML frameworks.
- **Lidstone / Laplace Smoothing ($S$):** Prevents zero-probability collapse on unseen feature-class combinations using configurable pseudo-counts ($S \in \{0, 0.5, 1\}$; default $S = 0.5$).
- **Underflow-Safe Log-Space Inference:** Computes unnormalized log-posteriors ($\log \Pr(C=c) + \sum \log \Pr(X_i=x_i \mid C=c)$) and converts them into calibrated class probabilities via the **Log-Sum-Exp** trick.
- **Sparse Text Serialization (`.nb`):** Persists only exact integer counts (omitting zeros) and the exact `double delta` parameter, guaranteeing bit-exact round-trip classification (`Ficheiro.le(grava(M)).classifica(x) == M.classifica(x)`) without ever reopening the training CSV.
- **Fast Leave-One-Out Cross-Validation:** Exploits the additivity of frequency counts to evaluate all $m$ folds from a single trained model in $\Theta(mnk)$ time instead of $\Theta(m^2nk)$, yielding mathematically identical results to retraining $m$ separate models.
- **Defensive Encapsulation:** Protects internal state using defensive copies (`Arrays.copyOf`) on ingestion (`Amostra.add`), reconstruction (`ModeloNB` constructor 2), and getters (`classes()`, `dominios()`).

---

## Architecture & Modules

All classes live in the default Java package for straightforward compilation and execution:

| File | Responsibility |
| :--- | :--- |
| **`Amostra.java`** | Rectangular dataset container backed by `ArrayList<int[]>`. Enforces uniform tuple length, performs defensive copies on `add`, computes feature domains (`domain`), joint counts (`count`), and class fibers (`fiber`). |
| **`ModeloNB.java`** | Core Naive Bayes engine. Stores `m`, `n`, `S`, sorted `classes`, feature `dominios`, class counts `nc` (`|T_c|`), and a jagged 3D count table `contagens[idxC][i][v]`. Provides single-pass training, `.nb` reconstruction with class realignment, `logPosterior`, deterministic `argmax` (`classifica`), and defensive getters. |
| **`Ficheiro.java`** | Handles exact serialization (`grava`) and order-independent deserialization (`le`) of the sparse `.nb` model format. |
| **`Avaliacao.java`** | Computes `confusaoLOO`, `exactidaoLOO`, and per-class `sensibilidade` (recall) using the single-model LOO subtraction trick. |
| **`LeitorCSV.java`** | Utility provided by the course (Lab 4) to parse comma-separated integer tuples with whitespace/CRLF stripping and validation. |
| **`Aprende.java`** | Swing GUI for loading a training CSV, selecting smoothing parameter $S$, training `ModeloNB`, viewing summary statistics, and exporting `.nb`. |
| **`Classifica.java`** | Swing GUI for loading a `.nb` model (strictly independent of the training CSV), classifying individual tuples with normalized Log-Sum-Exp probabilities, and evaluating test CSV files. |

> **Team & Individual Contributions:** This was a group academic project. I was primarily responsible for designing and implementing the core data structures and probabilistic engine (**`Amostra.java`** and **`ModeloNB.java`**), while my teammates implemented persistence (`Ficheiro.java`), evaluation (`Avaliacao.java`), and the desktop GUIs (`Aprende.java` and `Classifica.java`).

---

## Mathematical Formulation

Given a discretized tuple $x = (x_0, \dots, x_{n-1})$ with $x_i \in \{0, \dots, |D_i|-1\}$ and class variable $C$:

1. **Conditional Probability with Smoothing ($S$):**
   $$\Pr(X_i = v \mid C = c) = \frac{|T_{x_i=v, c}| + S}{|T_c| + S \cdot |D_i|}$$

2. **Log-Posterior Score (Unnormalized):**
   $$s_c(x) = \log\left(\frac{|T_c|}{m}\right) + \sum_{i=0}^{n-1} \log \Pr(X_i = x_i \mid C = c)$$
   *Ties are broken deterministically in favor of the smallest class label by iterating over the sorted `classes` array with a strict `>` comparison.*

3. **Log-Sum-Exp Normalization (for GUI probability display):**
   $$\Pr(C = c \mid x) = \frac{e^{s_c - s_{\max}}}{\sum_{c'} e^{s_{c'} - s_{\max}}}, \quad s_{\max} = \max_{c'} s_{c'}$$

4. **Structural Conservation Identities:**
   $$\sum_{v=0}^{|D_i|-1} |T_{x_i=v, c}| = |T_c| \quad \forall c, i \qquad \text{and} \qquad \sum_{c} |T_c| = m$$

---

## Complexity Analysis

Where $m$ = number of training tuples, $n$ = number of input features, $k$ = number of distinct classes:

- **Training (`new ModeloNB(T, S)`):** $\Theta(mn + m \log k)$ — single pass over the dataset with `Arrays.binarySearch` for class indexing.
- **Inference (`classifica(x)`):** $\Theta(k(n + \log k))$ — evaluates `logPosterior` for each class.
- **Memory:** $\Theta\left(k \sum_{i=0}^{n-1} |D_i|\right)$ — jagged 3D array sized strictly to each feature's domain $|D_i|$, and classes indexed internally from $0$ to $k-1$ to handle non-contiguous class labels cleanly.
- **Leave-One-Out Evaluation (`confusaoLOO`):** $\Theta(mnk)$ — vs. $\Theta(m^2nk)$ for naive retraining.

---

## Benchmark Results (Leave-One-Out, $S = 0.5$)

Evaluated on four discretized UCI datasets:

| Dataset | Tuples ($m$) | Features ($n$) | Classes ($k$) | LOO Accuracy ($S=0.5$) | Majority-Class Baseline |
| :--- | ---: | ---: | ---: | ---: | ---: |
| **`letter.csv`** | 20,000 | 16 | 26 | **0.743** | 0.041 |
| **`thyroid.csv`** | 2,643 | 20 | 2 | **0.968** | 0.920 |
| **`diabetes.csv`** | 768 | 8 | 2 | **0.767** | 0.651 |
| **`bcancer.csv`** | 683 | 10 | 2 | **0.783** | 0.824 |

> **Notable Insight (`bcancer.csv`):** Although global accuracy (535/683 ≈ 0.783) falls below the trivial majority-class baseline (563/683 ≈ 0.824) due to strong correlations among the 10 clinical measurements, the Naive Bayes classifier achieves **~89% sensitivity (107/120)** on the malignant class (`1`), whereas the majority-class baseline achieves **0%**.

---

## Getting Started

### Prerequisites
- **Java JDK 11+** (tested with standard `javac` / `java`).

### Compile & Run
```bash
# Compile all classes in the default package
javac -d . *.java

# Launch the training GUI (loads CSV, trains ModeloNB, exports .nb)
java Aprende

# Launch the inference GUI (loads .nb only, classifies tuples & test CSVs)
java Classifica
```

---

## Sparse `.nb` File Format

```text
NB 1
m <total_tuples>
n <num_features>
delta <smoothing_S>
dom <|D_0|> <|D_1|> ... <|D_{n-1}|>
priori <class_label> <|T_c|>
cont <class_label> <feature_idx> <value> <count>   # written only when count > 0
```
