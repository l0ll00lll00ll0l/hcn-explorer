package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@SuperBuilder
@Slf4j
public class TransitionNode extends MatrixNode{


    public static void reset() { lastTransition = null;    }

    private final int transitionFrom;
    private final int transitionTo;
    private Prime lastPrime;

    /*
    private Prime releaseFirstIndex() {
        ScientificNumber valueExcluded = new ScientificNumber(Math.pow(indexes.get(0).getIntValue(), transitionFrom), 0);
        ScientificNumber factorExcluded = new ScientificNumber(transitionFrom + 1, 0);
        bodyNodes.forEach((key, transition) -> {
            transition.setValue(transition.getValue().divide(valueExcluded));
            transition.setFactor(transition.getFactor().divide(factorExcluded));
        });
        return indexes.remove(0);
    }

    private void prepareNodeForBodyNodeCreation(Prime newPrime) {

        indexes.add(newPrime);
        ScientificNumber valueMultiplier = new ScientificNumber(Math.pow(indexes.get(indexes.size() - 1).getIntValue(), transitionTo), 0);

        bodyNodes.values().forEach(bodyNode -> {
            bodyNode.setValue(bodyNode.getValue().multiply(valueMultiplier));
            bodyNode.setFactor(bodyNode.getFactor().multiply(new ScientificNumber(transitionTo + 1, 0)));
        });
        bodyList.forEach(body -> {
            body.setValue(body.getValue().multiply(valueMultiplier));
            body.setFactor(body.getFactor().multiply(new ScientificNumber(transitionTo + 1, 0)));
        });

        HcnGenerator hcnGenerator = HcnGenerator.getLastHcnGenerator();
        while (hcnGenerator != null) {
            hcnGenerator.setValue(hcnGenerator.getValue().multiply(valueMultiplier));
            hcnGenerator.setFactor(hcnGenerator.getFactor().multiply(new ScientificNumber(transitionTo + 1, 0)));
            hcnGenerator = hcnGenerator.getPreviousHcnGenerator();
        }
    }

     */

    @Override
    public String toString() {
        return "TransitionNode{" +
                "transitionFrom=" + transitionFrom +
                ", transitionTo=" + transitionTo +
                ", indexes=" + firstPrime.getIndex() + "-" + lastPrime.getIndex() +
                '}';
    }

    @Override
    protected void createNextBodyNode() {
        //log.debug("createNextBodyNode: (TransitionNode) {}", this);
        if (nextMatrixNode == null) {
            lastPrime = lastPrime.calculateNextPrimeIfNeeded();
        } else {

        }
        updateBodyNodeValueAndFactorWithLastPrime();
        provideNextBodyNode();
    }

    private void updateBodyNodeValueAndFactorWithLastPrime() {
        /*
        ScientificNumber valueMultiplier = new ScientificNumber(Math.pow(lastPrime.getIntValue(), transitionTo), 0);
        ScientificNumber factorMultiplier = new ScientificNumber(transitionTo + 1, 0);
        BodyNode bodyNodeToRecalculateValues = smallestExtendableBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().multiply(valueMultiplier));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().multiply(factorMultiplier));

            Body activeBody = bodyNodeToRecalculateValues.getSmallestActiveBody();
            while (activeBody != null) {
                activeBody.setValue(activeBody.getValue().multiply(valueMultiplier));
                activeBody.setFactor(activeBody.getFactor().multiply(factorMultiplier));
                activeBody = activeBody.getNextActiveBody();
            }

            bodyNodeToRecalculateValues.getDiscardedOffsprings().forEach(offspring -> {
                offspring.setValue(offspring.getValue().multiply(valueMultiplier));
                offspring.setFactor(offspring.getFactor().multiply(factorMultiplier));
            });

            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }
        generatedBodies.forEach(generatedBody -> {
            generatedBody.setValue(generatedBody.getValue().multiply(valueMultiplier));
            generatedBody.setFactor(generatedBody.getFactor().multiply(factorMultiplier));
        });
        valueLimit = valueLimit.multiply(valueMultiplier);

         */

    }

    public void updateBodyNodeValueAndFactorWithoutFirstPrime() {
        ScientificNumber valueExcluded = new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionFrom), 0);
        ScientificNumber factorExcluded = new ScientificNumber(transitionFrom + 1, 0);
        BodyNode bodyNodeToRecalculateValues = smallestExtendableBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().divide(valueExcluded));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().divide(factorExcluded));
            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }
        firstPrime = firstPrime.getNextPrime();
    }

    @Override
    protected void provideNextBodyNode() {
        largestExtendableBodyNode = nextBodyNode;
        nextBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(largestExtendableBodyNode.getBodyNodeId() + 1).smallerBodyNode(largestExtendableBodyNode)
                .value(largestExtendableBodyNode.getValue().multiply(lastPrime.getValue())).smallerBodyNode(largestExtendableBodyNode)
                .factor(largestExtendableBodyNode.getFactor().multiply(new ScientificNumber((double) (transitionFrom + 1) / (transitionTo + 1), 0)))
                .build();
        largestExtendableBodyNode.setLargerBodyNode(nextBodyNode);
    }

    @Override
    public String GUItabName() {
        return "T " + transitionTo;
    }

    @Override
    public boolean isParentBodyNodeIsSuitableForBodyNode(BodyNode parentCandidate, BodyNode offspringCandidate) {
        return !(prevMatrixNode instanceof ApiNode) || parentCandidate.getBodyNodeId() >= transitionFrom;
    }
}
