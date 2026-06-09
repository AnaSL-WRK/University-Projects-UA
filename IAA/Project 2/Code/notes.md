
## 13. Explainability with SHAP

### Rows : features
- **Top** = most important features
- **Bottom** = less important

### Dots : candidates

### X-axis : impact on prediction
- **Right (positive)** = pushes towards Selected (1)
- **Left (negative)** = pushes towards Not Selected (0)

### Color : feature value
- **🔴 Red** = high value
- **🔵 Blue** = low value



- cross validation:
    instead of training the model once and evaluating it once, the training data is divided into several parts, called folds. For example, with 5-fold cross-validation:
        The training data is split into 5 parts.
        The model trains on 4 parts.
        It validates on the remaining part.
        This is repeated 5 times, each time using a different part as validation.
        The final CV score is the average of the 5 validation results.

    This helps check whether the model performs consistently or whether it only worked well because of a lucky split.


- 1. Precision
Precision answers this question:
Of all the candidates the model predicted as selected, how many were actually selected?
Precision = True Positives / (True Positives + False Positives)
Precision = correctly predicted selected candidates / all candidates predicted as selected
Low precision means the model is selecting too many candidates who should actually be rejected. These are false positives.

- 2. Recall
Recall answers this question:
Of all the candidates who were actually selected, how many did the model correctly find?
Recall = True Positives / (True Positives + False Negatives)
Recall = correctly predicted selected candidates / all actually selected candidates
Low recall means the model is missing candidates who should be selected. These are false negatives.

- f1
The F1-score combines precision and recall into a single metric. Precision measures how many candidates predicted as selected were actually selected, while recall measures how many actually selected candidates were correctly identified by the model. This metric is useful because it balances false positives and false negatives, which is important in a recruitment context where both incorrect selection and incorrect rejection have consequences.

- test accuracy
Out of all candidates in the test set, how many did the model classify correctly?
Test accuracy is useful because it gives a simple general idea of model performance on data that the model did not see during training.
It helps answer:
Does the model generalize reasonably well to new candidates?


- Confusion matrix
```text
                 Predicted Rejected   Predicted Selected
Actual Rejected        TN                    FP
Actual Selected        FN                    TP
```

**TP** = true positives: selected candidates correctly predicted as selected
**TN** = true negatives: rejected candidates correctly predicted as rejected
**FP** = false positives: rejected candidates incorrectly predicted as selected
**FN** = false negatives: selected candidates incorrectly predicted as rejected

From these values, you can calculate:

`Accuracy` - How many predictions were correct overall.
`Accuracy = {TP + TN}/{TP + TN + FP + FN}`


`Precision` - Of the candidates predicted as selected, how many were actually selected.
`Precision = {TP}/{TP + FP}`


`Recall / TPR` - Of the candidates actually selected, how many the model correctly found.
`Recall = TPR = {TP}/{TP + FN}`


`F1-score`- A balance between precision and recall.
`F1 = 2 x {Precision x Recall}/{Precision + Recall}`


`False Positive Rate` - Of the actually rejected candidates, how many were wrongly predicted as selected.
`FPR = {FP}/{FP + TN}`


`False Negative Rate` - Of the actually selected candidates, how many were wrongly predicted as rejected.
`FNR = {FN}/{FN + TP}`

`Specificity / True Negative Rate` - Of the rejected candidates, how many were correctly identified as rejected.
`Specificity = TNR = {TN}/{TN + FP}`


- ROC AUC 
how well a binary classification model separates the two classes
ROC AUC looks at the model’s predicted probabilities. 
For example, Logistic Regression may predict:
Candidate A: 0.80 probability of Selected
Candidate B: 0.35 probability of Selected
ROC AUC measures whether the model generally gives higher scores to truly selected candidates than to truly rejected candidates.
ROC AUC = 0.5  -> random performance
ROC AUC = 1.0  -> perfect separation
ROC AUC < 0.5  -> worse than random

## What the 95% confidence interval is
Imagine you ran the same evaluation 100 times on 100 slightly different test sets. The 95% CI is the range that would contain the true value in 95 of those 100 runs. It tells you not just what the metric is, but how much you can trust that number given the size of your sample. A narrow interval means the result is stable regardless of which candidates were tested. A wide interval means the result is sensitive to the specific sample — your test set is only 400 candidates split across two gender groups, so some instability is expected.
From your results:

DP difference: observed 0.041, 95% CI [0.002, 0.112]
EOD: observed 0.050, 95% CI [0.002, 0.144]
FPR difference: observed 0.070, 95% CI [0.003, 0.192]

All three lower bounds are close to zero, meaning you cannot rule out that the true difference is negligible. The upper bounds are non-trivial, meaning you also cannot rule out a moderate gap. The honest conclusion is: the differences are small but the test set is too small to be precise about them.


## Threshold optimization
The model normally classifies a candidate as "Selected" whenever the predicted probability is above 0.5. Threshold adjustment asks: what if we raise or lower that cutoff? A higher threshold means the model only predicts Selected when it's more confident, which tends to reduce predictions overall and can shift fairness metrics.
The graph shows what happens across thresholds from 0.30 to 0.75. The blue line is F1 — it rises as the threshold increases from very low values and plateaus around 0.50. The orange dashed line is DP Difference — it fluctuates and hits a low point right around 0.51.
Your results are actually excellent. At threshold 0.51 — barely different from the default:

F1 stays identical at 0.6058
Accuracy drops by only 0.25% (0.62 → 0.6175)
DP difference drops from 0.0177 to 0.001 — a 94% reduction
EOD drops from 0.0182 to 0.0004 — a 98% reduction

This is the ideal outcome: a tiny threshold change essentially eliminates both fairness gaps at no cost to performance. This directly answers the teacher's concern about not trying to optimise fairness.