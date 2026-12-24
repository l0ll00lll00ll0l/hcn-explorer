package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Getter
@Setter
@SuperBuilder
@Slf4j
public abstract class MatrixNode {

    public static MatrixNode lastTransition;
    public static MatrixNode getLastTransition() {return lastTransition;}
    public static void reset() {lastTransition = null;}

    public static List<Body> pollNextBody() {
        ScientificNumber matrixExtensionLimit = lastTransition.valueLimit.multiply(new ScientificNumber(2, 0));
        lastTransition.extendMatrix(matrixExtensionLimit);
        while (lastTransition.getSmallestExtendableBodyNode().hasBodyNodeExceededExtensionLimit()) {
            lastTransition.getSmallestExtendableBodyNode().deactivate();
        }
        Matrix.increasePollBodyCounter();
        return new ArrayList<>(lastTransition.getGeneratedBodies());
    }

    protected MatrixNode prevMatrixNode;
    protected MatrixNode nextMatrixNode;
    protected Integer tempId;
    protected Body limitBody;
    protected BodyNode nextBodyNode;
    protected BodyNode smallestExtendableBodyNode;
    protected BodyNode largestExtendableBodyNode;
    protected BodyNode smallestProviderBodyNode;
    protected Prime firstPrime;
    protected ScientificNumber valueLimit;
    protected final TreeSet<Body> generatedBodies = new TreeSet<>();

    public BodyNode getBodyNode(int bodyNodeId) {
        if (bodyNodeId < smallestProviderBodyNode.getBodyNodeId()) {return null;}
        BodyNode walker = smallestProviderBodyNode;
        while (walker != null && walker.getBodyNodeId() < bodyNodeId) {walker = walker.getLargerBodyNode();}
        return walker;
    }

    protected abstract void provideNextBodyNode();
    protected abstract void createNextBodyNode();
    public abstract String GUItabName();

    private void apiNodeCreationCheck() {
        //log.info("BEFORE ApiNode.getLastApiNode() {}, this: {}", ApiNode.getLastApiNode(), this);
        if (this.equals(ApiNode.getLastApiNode())) {
            if (nextMatrixNode == null) {
                if (largestExtendableBodyNode.getBodyNodeId() > 1) {
                    Prime next = lastTransition.firstPrime.calculateNextPrimeIfNeeded();
                    ApiNode newApiNode = ApiNode.builder().prevMatrixNode(lastTransition).valueLimit(lastTransition.valueLimit.multiply(next.getValue())).firstPrime(next).nextMatrixNode(null).build();
                    ApiNode.setLastApiNode(newApiNode);
                    lastTransition.nextMatrixNode = newApiNode;
                    lastTransition = newApiNode;
                    //log.info(" 1 {}", newApiNode.getPrevMatrixNode().getLargestExtendableBodyNode());
                    newApiNode.initializeAsLastMatrixNode();
                }
            } else {
                TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
                if (largestExtendableBodyNode.getBodyNodeId() > transitionNode.getTransitionFrom()) {
                    ApiNode.builder().build().create();
                    nextMatrixNode.extendMatrix(nextMatrixNode.valueLimit);
                }
            }
        }
        //log.info("AFTER ApiNode.getLastApiNode() {}, this: {}", ApiNode.getLastApiNode(), this);
    }

    private void generateAndSortBodies() {
        generatedBodies.clear();
        nextBodyNodeActivationCheck();

        BodyNode bodyProvider = getSmallestExtendableBodyNode();
        while (bodyProvider != nextBodyNode) {
            List<Body> newBodies = bodyProvider.generateBodiesForBodyNode(valueLimit);
            newBodies.forEach(this::addGeneratedBody);
            bodyProvider = bodyProvider.getLargerBodyNode();
        }

        for (Body generatedBody : generatedBodies) {
            if (generatedBody.getBodyNode().getSmallestActiveBody() == null) {
                generatedBody.getBodyNode().setSmallestActiveBody(generatedBody);
                generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                generatedBody.getBodyNode().setFirstActiveBody(generatedBody);
            } else {
                generatedBody.getBodyNode().getLargestActiveBody().setNextActiveBody(generatedBody);
                generatedBody.setPrevActiveBody(generatedBody.getBodyNode().getLargestActiveBody());
                generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
            }
            generatedBody.getParentNodeConnection().setHasActiveOffspring(true);
            generatedBody.getParent().getSuperiorOffSprings().add(generatedBody);
            limitBody = generatedBody;
        }
    }

    private void addGeneratedBody(Body body) {
        Body floor = generatedBodies.floor(body);
        Body limit = floor != null ? floor : limitBody;
        if (limit != null && limit.getFactor().isNotSmallerThan(body.getFactor())) {
            discard(body, limit);
            return;
        }
        Body ceiling = generatedBodies.ceiling(body);
        while (ceiling != null && ceiling.getFactor().isNotBiggerThan(body.getFactor())) {
            discard(ceiling, body);
            generatedBodies.remove(ceiling);
            ceiling = generatedBodies.ceiling(body);
        }
        generatedBodies.add(body);
    }

    private void discard(Body discardedBody, Body superiorBody) {
        discardedBody.getBodyNode().getDiscardedOffsprings().add(discardedBody);
        discardedBody.getParent().getDiscardedOffSprings().add(discardedBody);
        if (superiorBody.getBodyNode().getBodyNodeId() < discardedBody.getBodyNode().getBodyNodeId()) {
            discardedBody.setExtendable(false);
            discardedBody.getParent().deactivate();
        }
    }

    protected boolean isJoiningPncCreated() {
        if (nextBodyNode.getNextActiveParentNodeConnection() == null) {
            BodyNode smallestSuitableBodyProvider = prevMatrixNode.smallestProviderBodyNode;
            while (smallestSuitableBodyProvider != null) {
                if (isParentBodyNodeIsSuitableForNextBodyNode(smallestSuitableBodyProvider)) {
                    if (smallestSuitableBodyProvider.getSmallestActiveBody() != null) {
                        nextBodyNode.setFirstPnc(ParentNodeConnection.builder().localNode(nextBodyNode).parentBodyProvider(smallestSuitableBodyProvider).prevPnc(null).build());
                        nextBodyNode.setNextActiveParentNodeConnection(nextBodyNode.getFirstPnc());
                        smallestSuitableBodyProvider.getOffSpringPncs().add(nextBodyNode.getFirstPnc());
                        return true;
                    }
                    break;
                } else {
                    smallestSuitableBodyProvider = smallestSuitableBodyProvider.getLargerBodyNode();
                }
            }
        } else {
            return true;
        }
        return false;
    }

    protected boolean isJoiningParentBodyCreated() {
        if (isJoiningPncCreated()) {
            if (nextBodyNode.getNextActiveParentNodeConnection().getJoiningParentBody() != null) {
                return true;
            } else if (nextBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getSmallestActiveBody() != null) {
                    nextBodyNode.getNextActiveParentNodeConnection().setJoiningParentBody(nextBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getSmallestActiveBody());
                    return true;
            }
        }
        return false;
    }

    private void nextBodyNodeActivationCheck() {
        if (isJoiningParentBodyCreated()) {

            if (!nextBodyNode.getNextActiveParentNodeConnection().getJoiningParentBody().isExtendable()) {
                nextBodyNode.getNextActiveParentNodeConnection().setJoiningParentBody(null);
                if (!isJoiningParentBodyCreated()) {
                    return;
                }
            }

            ScientificNumber joiningValue = nextBodyNode.getNextActiveParentNodeConnection().calculateJoiningValue();
            if (joiningValue.isNotBiggerThan(valueLimit)) {
                nextBodyNode.setSmallestActiveParentNodeConnection(nextBodyNode.getNextActiveParentNodeConnection());
                nextBodyNode.setLargestActiveParentNodeConnection(nextBodyNode.getNextActiveParentNodeConnection());
                nextBodyNode.getSmallestActiveParentNodeConnection().createBody(nextBodyNode.getNextActiveParentNodeConnection().getJoiningParentBody());
                nextBodyNode.setNextActiveParentNodeConnection(null);
                addGeneratedBody(nextBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
                createNextBodyNode();
            }
        }
    }

    protected abstract boolean isParentBodyNodeIsSuitableForNextBodyNode(BodyNode parentCandidate);


    protected void extendMatrix(ScientificNumber matrixExtensionLimit) {
        this.valueLimit = matrixExtensionLimit;
        if (prevMatrixNode != null) {
            ScientificNumber extensionLimit = matrixExtensionLimit.divide(getSmallestExtendableBodyNode().getValue());
            if (extensionLimit.isBiggerThan(prevMatrixNode.limitBody.getValue())) {prevMatrixNode.extendMatrix(extensionLimit);}
            generateAndSortBodies();
            apiNodeCreationCheck();
        }  else {
            extendFirstMatrixNode(matrixExtensionLimit);
        }
    }

    private void extendFirstMatrixNode(ScientificNumber matrixExtensionLimit) {
        while (nextBodyNode.getSmallerBodyNode().getValue().isSmallerThan(matrixExtensionLimit)) {
            createNextBodyNode();
            limitBody = Body.builder().bodyNode(largestExtendableBodyNode).parent(null).value(largestExtendableBodyNode.getValue())
                    .factor(largestExtendableBodyNode.getFactor()).build();
            largestExtendableBodyNode.setSmallestActiveBody(limitBody);
            largestExtendableBodyNode.setLargestActiveBody(limitBody);
            largestExtendableBodyNode = null;
        }
    }
}
