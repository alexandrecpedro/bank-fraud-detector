---
paths:
  - "src/**/weka/fraud/**/*Training*"
  - "src/**/*Dataset*"
  - "src/**/*Evaluat*"
  - "src/**/infrastructure/weka/**"
  - "src/**/*Weka*"
  - "src/**/*Model*"
  - "src/**/infrastructure/data/**"
  - "src/main/resources/data/**"
  - "src/**/*FraudThreshold*"
---

# Training and model

- Training data (fictitious) lives in `src/main/resources/data`, with the columns `amount`, `origin` and `isFraud`; `transactions.arff` and `transactions.csv` hold the same examples, change both together.
- The source is chosen with `fraud.model.training-source`: `arff` (default, `ArffTrainingDataProvider`) or `csv` (`CsvTrainingDataProvider`); `fraud.model.training-data` replaces the file of the active source.
- Dataset reading and validation belong to `WekaTrainingDataReader`; each provider only chooses the Weka `Loader`.
- File data is imported into the database before training: the file providers implement `ITrainingDataSource`, and `TrainingDatasetService` implements `ITrainingDataProvider`.
- A dataset is identified by the checksum of its examples and imported only when it is absent; changed content creates a new dataset and the old ones are kept as history.
- Training reads the stored examples ordered by `id` (their order matters to J48).
- The model says fraud when its probability reaches `fraud.model.threshold` (`FraudThreshold`, above 0 up to 1, default 0.5); responses return it as `fraudProbability`. The model evaluation does not apply the threshold.
- Training robustness: an invalid dataset row is skipped with a `warn`; a missing column, a non-numeric `amount` or the absence of one of the classes (fraud and legitimate) rejects the training.
- `WekaFraudDetector` trains a copy of the classifier and publishes it only on success; a failed retraining keeps the previous model.
- Training runs in the background through `ModelTrainingService` (uses an `Executor`), both at startup (`ModelTrainingRunner`) and from the endpoint; one training at a time.
- Each successful training evaluates the model and stores the result; a failed evaluation does not fail the training. The metrics include `prAuc` and `baselinePrAuc` (area under the precision-recall curve of the fraud class); evaluations stored before migration `V6` have both null.
- A training failure does not bring the application down; without a previous model, health is `OUT_OF_SERVICE` and predictions answer 503; there is no automatic retry.
