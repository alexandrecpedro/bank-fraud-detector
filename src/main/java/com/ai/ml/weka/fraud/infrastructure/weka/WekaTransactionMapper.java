package com.ai.ml.weka.fraud.infrastructure.weka;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import org.springframework.stereotype.Component;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class WekaTransactionMapper {
    private final Attribute amountAttribute = new Attribute(EDatasetAttribute.AMOUNT.getLabel());
    private final Attribute originAttribute = new Attribute(EDatasetAttribute.ORIGIN.getLabel(),
            Arrays.stream(EOrigin.values()).map(EOrigin::getLabel).toList());
    private final Attribute fraudAttribute = new Attribute(EDatasetAttribute.IS_FRAUD.getLabel(),
        Arrays.stream(EFraudLabel.values()).map(EFraudLabel::getLabel).toList());

    private final Instances header = createHeader();

    public Instances toDataset(List<TrainingExample> examples) {
        Instances dataset = new Instances(this.header, examples.size());
        for (TrainingExample example : examples) {
            Instance instance = toInstance(example.transaction());
            instance.setValue(this.fraudAttribute, EFraudLabel.of(example.isFraud()).getLabel());
            dataset.add(instance);
        }
        return dataset;
    }
    public Instance toInstance(Transaction transaction) {
        Instance instance = new DenseInstance(this.header.numAttributes());
        instance.setDataset(this.header);
        instance.setValue(this.amountAttribute, transaction.amount());
        instance.setValue(this.originAttribute, transaction.origin().getLabel());
        return instance;
    }
    public int fraudClassIndex() {
        return this.fraudAttribute.indexOfValue(EFraudLabel.FRAUD.getLabel());
    }

    public boolean isFraudPrediction(double prediction) {
        return EFraudLabel.fromLabel(this.fraudAttribute.value((int) prediction)).getIsFraud();
    }
    private Instances createHeader() {
        ArrayList<Attribute> attributes =
                new ArrayList<>(List.of(this.amountAttribute, this.originAttribute, this.fraudAttribute));
        Instances emptyDataset = new Instances("transactions", attributes, 0);
        emptyDataset.setClassIndex(emptyDataset.numAttributes() - 1);
        return emptyDataset;
    }
}
