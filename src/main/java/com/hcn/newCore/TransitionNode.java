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

        lastTransition = TransitionNode.builder().transitionFrom(2).transitionTo(1).factorLimit(new ScientificNumber(4, 0)).build();
        lastTransition.firstPrime = Prime.getFirstPrime().getNextPrime();
        lastTransition.lastPrime = Prime.getFirstPrime().getNextPrime();
        lastTransition.smallestActiveBodyNode = BodyNode.builder().parentNode(lastTransition).bodyNodeId(1).smallerBodyNode(null).value(new ScientificNumber(3, 0)).factor(new ScientificNumber(2, 0)).build();
        lastTransition.largestActiveBodyNode = lastTransition.smallestActiveBodyNode;
        lastTransition.nextBodyNode = BodyNode.builder().smallerBodyNode(lastTransition.smallestActiveBodyNode).largerBodyNode(null).parentNode(lastTransition).bodyNodeId(2).value(new ScientificNumber(9, 0)).factor(new ScientificNumber(3, 0)).build();
        lastTransition.smallestActiveBodyNode.setLargerBodyNode(lastTransition.nextBodyNode);
        ApiNode.getLastApiNode().setNextMatrixNode(lastTransition);
        lastTransition.setPrevMatrixNode(ApiNode.getLastApiNode());
        lastTransition.limitBody = Body.builder().bodyNode(lastTransition.smallestActiveBodyNode).parent(ApiNode.getLastApiNode().getLimitBody()).smallerBody(null).largerBody(null).value(new ScientificNumber(6, 0)).factor(new ScientificNumber(4, 0)).build();
        lastTransition.smallestActiveBodyNode.setSmallestActiveParentNodeConnection(ParentNodeConnection.builder().localNode(lastTransition.smallestActiveBodyNode).parentBodyProvider(ApiNode.getLastApiNode().smallestActiveBodyNode).limitBody(lastTransition.limitBody).prevPnc(null).activeBodyCounter(1).build());
        lastTransition.smallestActiveBodyNode.setLargeestActiveParentNodeConnection(lastTransition.smallestActiveBodyNode.getSmallestActiveParentNodeConnection());
        lastTransition.limitBody.setParentNodeConnection(lastTransition.smallestActiveBodyNode.getSmallestActiveParentNodeConnection());
        lastTransition.smallestActiveBodyNode.setSmallestActiveBody(lastTransition.limitBody);
        lastTransition.smallestActiveBodyNode.setLargestActiveBody(lastTransition.limitBody);
        lastTransition.smallestActiveBody = lastTransition.limitBody;
        lastTransition.smallestActiveBody.setOffspringState(OffspringState.SUPERIOR_OFFSPRING);
        ApiNode.getLastApiNode().getLimitBody().getActtiveOffsprings().add(lastTransition.limitBody);
        ApiNode.getLastApiNode().getLimitBody().getOffsprings().add(lastTransition.limitBody);

        return lastTransition;
    }

    private final int transitionFrom;
    private final int transitionTo;
    private Prime lastPrime;

    public static void pollNextBody() {
        ScientificNumber matrixExtensionLimit = lastTransition.getSmallestActiveBody().getFactor().multiply(new ScientificNumber(2, 0));
        //log.debug(" --------------------------------- {} ---------------------------------", matrixExtensionLimit);
        //log.debug("matrixExtensionLimit: {}", matrixExtensionLimit);
        lastTransition.extendMatrix(matrixExtensionLimit);
        //log.debug(" --------------------------------- extend done ---------------------------------");
        //lastTransition.generateBodies(bodyGenerationLimit);
        if(lastTransition.prevMatrixNode != null && lastTransition.prevMatrixNode.largestActiveBodyNode.getSmallestActiveParentNodeConnection() != null) {
            //log.debug(" prev: {}, factorLimit: {}", lastTransition.prevMatrixNode.largestActiveBodyNode, lastTransition.prevMatrixNode.largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
        }
        lastTransition.getSmallestActiveBody().delete();
        if(lastTransition.prevMatrixNode != null && lastTransition.prevMatrixNode.largestActiveBodyNode.getSmallestActiveParentNodeConnection() != null) {
            //log.debug("2 prev: {}, factorLimit: {}", lastTransition.prevMatrixNode.largestActiveBodyNode, lastTransition.prevMatrixNode.largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
        }
        //log.debug(" --------------------------------- delete done ---------------------------------");
        //lastTransition.generateBodies();
    }

    @Override
    protected void provideNextBodyNode() {
        largestActiveBodyNode = nextBodyNode;
        nextBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(largestActiveBodyNode.getBodyNodeId() + 1).smallerBodyNode(largestActiveBodyNode)
                .value(largestActiveBodyNode.getValue().multiply(lastPrime.getValueMultiplier())).smallerBodyNode(largestActiveBodyNode)
                .factor(largestActiveBodyNode.getFactor().multiply(new ScientificNumber((double) (transitionFrom + 1) / (transitionTo + 1), 0)))
                .build();
        largestActiveBodyNode.setLargerBodyNode(nextBodyNode);
        //log.debug(" provideNextBodyNode: {} v: {} f: {}", nextBodyNode, nextBodyNode.getValue(), nextBodyNode.getFactor());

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

    public ScientificNumber recalculateAfterFirstIndexSteal() {
        ScientificNumber valueExcluded = new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionFrom), 0);
        ScientificNumber factorExcluded = new ScientificNumber(transitionFrom + 1, 0);

        BodyNode activeTransition = smallestActiveBodyNode;
        while (activeTransition != null) {
            activeTransition.setValue(activeTransition.getValue().divide(valueExcluded));
            activeTransition.setFactor(activeTransition.getFactor().divide(factorExcluded));
            activeTransition = activeTransition.getLargerBodyNode();
        }
        return factorExcluded;
    }

    public BodyNode releaseSmallestActiveBodyNodeForApiNodeCreation() {
        BodyNode releasedNode = smallestActiveBodyNode;

        if (largestActiveBodyNode.equals(smallestActiveBodyNode)) {
            createNextBodyNode();
            smallestActiveBodyNode = smallestActiveBodyNode.getLargerBodyNode();
            largestActiveBodyNode = smallestActiveBodyNode;
            recalculateBodyNodeValueAndFactor();
            //log.debug("removing {}, transition nodes recalculated", releasedNode);
            firstPrime = firstPrime.getNextPrime();
            //log.debug("transitionNode bode transformation ended");
        } else {
            //TODO IMPLEMENT
            log.error("NOT IMPLEMENTED YET");
        }

        return releasedNode;
    }

    private void recalculateBodyNodeValueAndFactor() {
        ScientificNumber valueExcluded = new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionFrom), 0);
        ScientificNumber factorExcluded = new ScientificNumber(transitionFrom + 1, 0);
        BodyNode bodyNodeToRecalculateValues = smallestActiveBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            //log.debug(" BEFORE releaseSmallestActiveBodyNodeForApiNodeCreation: {} v: {} f: {}", bodyNodeToRecalculateValues, bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().divide(valueExcluded));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().divide(factorExcluded));
            //log.debug(" AFTER releaseSmallestActiveBodyNodeForApiNodeCreation: {} v: {} f: {}", bodyNodeToRecalculateValues, bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }
    }

    @Override
    protected void createNextBodyNode() {
        if (nextMatrixNode == null) {
            lastPrime = lastPrime.calculateNextPrimeIfNeeded();
        } else {

        }

        //log.debug(" createNextBodyNode bodyNode {} activated", largestActiveBodyNode);

        ScientificNumber valueMultiplier = new ScientificNumber(Math.pow(lastPrime.getIntValue(), transitionTo), 0);
        ScientificNumber factorMultiplier = new ScientificNumber(transitionTo + 1, 0);

        BodyNode bodyNodeToRecalculateValues = smallestActiveBodyNode;
        while (bodyNodeToRecalculateValues != null) {
            //log.debug(" BEFORE createNextBodyNode: {} v: {} f: {}", bodyNodeToRecalculateValues, bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues.setValue(bodyNodeToRecalculateValues.getValue().multiply(valueMultiplier));
            bodyNodeToRecalculateValues.setFactor(bodyNodeToRecalculateValues.getFactor().multiply(factorMultiplier));
            //log.debug(" AFTER createNextBodyNode: {} v: {} f: {}", bodyNodeToRecalculateValues, bodyNodeToRecalculateValues.getValue(), bodyNodeToRecalculateValues.getFactor());
            bodyNodeToRecalculateValues = bodyNodeToRecalculateValues.getLargerBodyNode();
        }

        provideNextBodyNode();
        factorLimit = factorLimit.multiply(factorMultiplier);
        //log.debug(" createNextBodyNode nextBodyNode {} determined", nextBodyNode);
    }

    @Override
    protected boolean isParentBodyNodeIsSuitableForNextBodyNode(BodyNode parentCandidate) {
        return !(prevMatrixNode instanceof ApiNode) || parentCandidate.getBodyNodeId() >= transitionFrom;
    }

    @Override
    public boolean isBodySuitableForBodyNode(Body previousParentBody, BodyNode bodyNode) {
        //log.debug("previousParentBody: {}, bodyNode: {}",previousParentBody, bodyNode);
        return true;
    }

}
