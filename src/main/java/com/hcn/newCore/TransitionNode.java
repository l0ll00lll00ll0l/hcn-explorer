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

    public static TransitionNode lastTransition;
    public static TransitionNode getLastTransition() {return lastTransition;}
    public static void reset() { lastTransition = null;    }

    public static TransitionNode initialize() {

        lastTransition = TransitionNode.builder().transitionFrom(2).transitionTo(1).valueLimit(new ScientificNumber(6, 0)).build();
        lastTransition.firstPrime = Prime.getFirstPrime().getNextPrime();
        lastTransition.lastPrime = Prime.getFirstPrime().getNextPrime();
        lastTransition.smallestExtendableBodyNode = BodyNode.builder().parentNode(lastTransition).bodyNodeId(1).smallerBodyNode(null).value(new ScientificNumber(3, 0)).factor(new ScientificNumber(2, 0)).build();
        lastTransition.largestExtendableBodyNode = lastTransition.smallestExtendableBodyNode;
        lastTransition.smallestProviderBodyNode = lastTransition.smallestExtendableBodyNode;
        lastTransition.nextBodyNode = BodyNode.builder().smallerBodyNode(lastTransition.smallestExtendableBodyNode).largerBodyNode(null).parentNode(lastTransition).bodyNodeId(2).value(new ScientificNumber(9, 0)).factor(new ScientificNumber(3, 0)).build();
        lastTransition.smallestExtendableBodyNode.setLargerBodyNode(lastTransition.nextBodyNode);
        ApiNode.getLastApiNode().setNextMatrixNode(lastTransition);
        lastTransition.setPrevMatrixNode(ApiNode.getLastApiNode());
        lastTransition.limitBody = Body.builder().bodyNode(lastTransition.smallestExtendableBodyNode).parent(ApiNode.getLastApiNode().getLimitBody()).value(new ScientificNumber(6, 0)).factor(new ScientificNumber(4, 0)).build();
        lastTransition.smallestExtendableBodyNode.setFirstPnc(ParentNodeConnection.builder().localNode(lastTransition.smallestExtendableBodyNode).parentBodyProvider(ApiNode.getLastApiNode().smallestProviderBodyNode).limitBody(lastTransition.limitBody).prevPnc(null).hasActiveOffspring(true).build());
        lastTransition.smallestExtendableBodyNode.setSmallestActiveParentNodeConnection(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.smallestExtendableBodyNode.setLargeestActiveParentNodeConnection(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.smallestExtendableBodyNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(lastTransition.smallestExtendableBodyNode).parentBodyProvider(ApiNode.getLastApiNode().nextBodyNode).limitBody(null).prevPnc(lastTransition.smallestExtendableBodyNode.getSmallestActiveParentNodeConnection()).build());
        ApiNode.getLastApiNode().getSmallestProviderBodyNode().getOffSpringPncs().add(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.limitBody.setParentNodeConnection(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.smallestExtendableBodyNode.setSmallestActiveBody(lastTransition.limitBody);
        lastTransition.smallestExtendableBodyNode.setLargestActiveBody(lastTransition.limitBody);
        lastTransition.smallestActiveBody = lastTransition.limitBody;
        lastTransition.smallestActiveBody.setOffspringState(OffspringState.SUPERIOR_OFFSPRING);
        ApiNode.getLastApiNode().getLimitBody().getActtiveOffsprings().add(lastTransition.limitBody);
        ApiNode.getLastApiNode().getLimitBody().getOffsprings().add(lastTransition.limitBody);
        //Body.getBodyBuffer().add(lastTransition.limitBody);
        return lastTransition;
    }

    private final int transitionFrom;
    private final int transitionTo;
    private Prime lastPrime;

    public static List<Body> pollNextBody() {
        Body limitBeforeExtension = lastTransition.limitBody;
        ScientificNumber matrixExtensionLimit = lastTransition.valueLimit.multiply(new ScientificNumber(2, 0));
        //log.debug(" --------------------------------- {} ---------------------------------", Body.getBodyBuffer().get(0));
        //log.debug("matrixExtensionLimit: {}", matrixExtensionLimit);
        lastTransition.extendMatrix(matrixExtensionLimit);
        //ScientificNumber lastActivityLimit = lastTransition.valueLimit.divide(new ScientificNumber(2, 0));
        //Body newActiveBody = lastTransition.limitBody;

        log.debug("Generated bodies: {}", lastTransition.getGeneratedBodies());
        //Body.getBodyBuffer().addAll(lastTransition.getGeneratedBodies());
        return new ArrayList<>(lastTransition.getGeneratedBodies());
    }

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
        ScientificNumber valueMultiplier = new ScientificNumber(Math.pow(lastPrime.getIntValue(), transitionTo), 0);
        ScientificNumber factorMultiplier = new ScientificNumber(transitionTo + 1, 0);
        //log.debug("valueMultiplier: {}, lfactorMultiplier: {}", valueMultiplier, factorMultiplier);
        BodyNode bodyNodeToRecalculateValues = smallestExtendableBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            //log.debug("bodyNodeToRecalculateValues BEF: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().multiply(valueMultiplier));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().multiply(factorMultiplier));
            //log.debug("bodyNodeToRecalculateValues AFT: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());


            Body activeBody = bodyNodeToRecalculateValues.getSmallestActiveBody();
            while (activeBody != null) {
                activeBody.setValue(activeBody.getValue().multiply(valueMultiplier));
                activeBody.setFactor(activeBody.getFactor().multiply(factorMultiplier));
                activeBody = activeBody.getNextActiveBody();
            }

            if (bodyNodeToRecalculateValues.getDiscardedOffsprings().size() > 0) {
                log.debug(" list: {}", bodyNodeToRecalculateValues.getDiscardedOffsprings());
            }
            bodyNodeToRecalculateValues.getDiscardedOffsprings().forEach(offspring -> {
                offspring.setValue(offspring.getValue().multiply(valueMultiplier));
                offspring.setFactor(offspring.getFactor().multiply(factorMultiplier));
            });




            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }
        generatedBodies.forEach(generatedBody -> {
            log.debug("generatedBody {}", generatedBody);
            generatedBody.setValue(generatedBody.getValue().multiply(valueMultiplier));
            generatedBody.setFactor(generatedBody.getFactor().multiply(factorMultiplier));
        });
        valueLimit = valueLimit.multiply(valueMultiplier);

    }

    public void updateBodyNodeValueAndFactorWithoutFirstPrime() {
        ScientificNumber valueExcluded = new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionFrom), 0);
        ScientificNumber factorExcluded = new ScientificNumber(transitionFrom + 1, 0);
        //log.debug("valueExcluded: {}, lfactorMultiplier: {}", valueExcluded, factorExcluded);
        BodyNode bodyNodeToRecalculateValues = smallestExtendableBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            //log.debug("bodyNodeToRecalculateValues BEF: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().divide(valueExcluded));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().divide(factorExcluded));
            //log.debug("bodyNodeToRecalculateValues AFT: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());


            /*
            Body activeBody = bodyNodeToRecalculateValues.getSmallestActiveBody();
            while (activeBody != null) {
                activeBody.setValue(activeBody.getValue().divide(valueExcluded));
                activeBody.setFactor(activeBody.getFactor().divide(factorExcluded));
                activeBody = activeBody.getNextActiveBody();
            }
             */

            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }
    }

    @Override
    protected void provideNextBodyNode() {
        largestExtendableBodyNode = nextBodyNode;
        nextBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(largestExtendableBodyNode.getBodyNodeId() + 1).smallerBodyNode(largestExtendableBodyNode)
                .value(largestExtendableBodyNode.getValue().multiply(lastPrime.getValue())).smallerBodyNode(largestExtendableBodyNode)
                .factor(largestExtendableBodyNode.getFactor().multiply(new ScientificNumber((double) (transitionFrom + 1) / (transitionTo + 1), 0)))
                .build();
        //log.debug("largestActiveBodyNode.getValue(): {}, lastPrime.getValue(): {}", largestExtendableBodyNode.getValue(), lastPrime.getValue());
        largestExtendableBodyNode.setLargerBodyNode(nextBodyNode);
    }

    @Override
    public String GUItabName() {
        return "T " + transitionTo;
    }

    @Override
    protected boolean isParentBodyNodeIsSuitableForNextBodyNode(BodyNode parentCandidate) {
        return !(prevMatrixNode instanceof ApiNode) || parentCandidate.getBodyNodeId() >= transitionFrom;
    }
}
