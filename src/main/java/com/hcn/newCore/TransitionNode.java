package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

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
        lastTransition.smallestActiveBodyNode = BodyNode.builder().parentNode(lastTransition).bodyNodeId(1).smallerBodyNode(null).value(new ScientificNumber(3, 0)).factor(new ScientificNumber(2, 0)).build();
        lastTransition.largestActiveBodyNode = lastTransition.smallestActiveBodyNode;
        lastTransition.nextBodyNode = BodyNode.builder().smallerBodyNode(lastTransition.smallestActiveBodyNode).largerBodyNode(null).parentNode(lastTransition).bodyNodeId(2).value(new ScientificNumber(9, 0)).factor(new ScientificNumber(3, 0)).build();
        lastTransition.smallestActiveBodyNode.setLargerBodyNode(lastTransition.nextBodyNode);
        ApiNode.getLastApiNode().setNextMatrixNode(lastTransition);
        lastTransition.setPrevMatrixNode(ApiNode.getLastApiNode());
        lastTransition.limitBody = Body.builder().bodyNode(lastTransition.smallestActiveBodyNode).parent(ApiNode.getLastApiNode().getLimitBody()).smallerBody(null).largerBody(null).value(new ScientificNumber(6, 0)).factor(new ScientificNumber(4, 0)).build();
        lastTransition.smallestActiveBodyNode.setFirstPnc(ParentNodeConnection.builder().localNode(lastTransition.smallestActiveBodyNode).parentBodyProvider(ApiNode.getLastApiNode().smallestActiveBodyNode).limitBody(lastTransition.limitBody).prevPnc(null).hasActiveOffspring(true).build());
        lastTransition.smallestActiveBodyNode.setSmallestActiveParentNodeConnection(lastTransition.smallestActiveBodyNode.getFirstPnc());
        lastTransition.smallestActiveBodyNode.setLargeestActiveParentNodeConnection(lastTransition.smallestActiveBodyNode.getFirstPnc());
        lastTransition.smallestActiveBodyNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(lastTransition.smallestActiveBodyNode).parentBodyProvider(ApiNode.getLastApiNode().nextBodyNode).limitBody(null).prevPnc(lastTransition.smallestActiveBodyNode.getSmallestActiveParentNodeConnection()).build());
        ApiNode.getLastApiNode().getSmallestActiveBodyNode().getOffSpringPncs().add(lastTransition.smallestActiveBodyNode.getFirstPnc());
        lastTransition.limitBody.setParentNodeConnection(lastTransition.smallestActiveBodyNode.getFirstPnc());
        lastTransition.smallestActiveBodyNode.setSmallestActiveBody(lastTransition.limitBody);
        lastTransition.smallestActiveBodyNode.setLargestActiveBody(lastTransition.limitBody);
        lastTransition.smallestActiveBody = lastTransition.limitBody;
        lastTransition.smallestActiveBody.setOffspringState(OffspringState.SUPERIOR_OFFSPRING);
        ApiNode.getLastApiNode().getLimitBody().getActtiveOffsprings().add(lastTransition.limitBody);
        ApiNode.getLastApiNode().getLimitBody().getOffsprings().add(lastTransition.limitBody);
        Body.getBodyBuffer().add(lastTransition.limitBody);
        return lastTransition;
    }

    private final int transitionFrom;
    private final int transitionTo;
    private Prime lastPrime;

    public static Body pollNextBody() {
        ScientificNumber matrixExtensionLimit = Body.getBodyBuffer().get(0).getValue().multiply(new ScientificNumber(2, 0));
        //log.debug(" --------------------------------- {} ---------------------------------", Body.getBodyBuffer().get(0));
        //log.debug("matrixExtensionLimit: {}", matrixExtensionLimit);
        lastTransition.extendMatrix(matrixExtensionLimit);
        //log.debug("Generated bodies: {}", lastTransition.getGeneratedBodies());
        Body.getBodyBuffer().addAll(lastTransition.getGeneratedBodies());
        return Body.getBodyBuffer().remove(0);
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

    public BodyNode releaseSmallestActiveBodyNodeForApiNodeCreation() {
        log.debug("releaseSmallestActiveBodyNodeForApiNodeCreation: {}", this);
        BodyNode releasedNode = smallestActiveBodyNode;

        if (largestActiveBodyNode.equals(smallestActiveBodyNode)) {
            createNextBodyNode();
            smallestActiveBodyNode = smallestActiveBodyNode.getLargerBodyNode();
            largestActiveBodyNode = smallestActiveBodyNode;
            updateBodyNodeValueAndFactorWithoutFirstPrime();
            firstPrime = firstPrime.getNextPrime();
        } else {
            //TODO IMPLEMENT
            log.error("NOT IMPLEMENTED YET");
        }

        return releasedNode;
    }

    @Override
    protected void createNextBodyNode() {
        log.debug("createNextBodyNode: (TransitionNode) {}", this);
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
        log.debug("valueMultiplier: {}, lfactorMultiplier: {}", valueMultiplier, factorMultiplier);
        BodyNode bodyNodeToRecalculateValues = smallestActiveBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            log.debug("bodyNodeToRecalculateValues BEF: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().multiply(valueMultiplier));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().multiply(factorMultiplier));
            log.debug("bodyNodeToRecalculateValues AFT: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }
        valueLimit = valueLimit.multiply(valueMultiplier);
    }

    private void updateBodyNodeValueAndFactorWithoutFirstPrime() {
        ScientificNumber valueExcluded = new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionFrom), 0);
        ScientificNumber factorExcluded = new ScientificNumber(transitionFrom + 1, 0);
        log.debug("valueExcluded: {}, lfactorMultiplier: {}", valueExcluded, factorExcluded);
        BodyNode bodyNodeToRecalculateValues = smallestActiveBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            log.debug("bodyNodeToRecalculateValues BEF: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().divide(valueExcluded));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().divide(factorExcluded));
            log.debug("bodyNodeToRecalculateValues AFT: {}, {}", bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }
    }

    @Override
    protected void provideNextBodyNode() {
        largestActiveBodyNode = nextBodyNode;
        nextBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(largestActiveBodyNode.getBodyNodeId() + 1).smallerBodyNode(largestActiveBodyNode)
                .value(largestActiveBodyNode.getValue().multiply(lastPrime.getValue())).smallerBodyNode(largestActiveBodyNode)
                .factor(largestActiveBodyNode.getFactor().multiply(new ScientificNumber((double) (transitionFrom + 1) / (transitionTo + 1), 0)))
                .build();
        log.debug("largestActiveBodyNode.getValue(): {}, lastPrime.getValue(): {}", largestActiveBodyNode.getValue(), lastPrime.getValue());
        largestActiveBodyNode.setLargerBodyNode(nextBodyNode);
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
