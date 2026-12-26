package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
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
    protected Body firstActiveBody;
    protected Body smallestActiveBody;
    protected Body largestActiveBody;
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
        if (this.equals(ApiNode.getLastApiNode())) {
            if (nextMatrixNode == null) {
                if (largestExtendableBodyNode.getBodyNodeId() > 1) {
                    Prime next = lastTransition.firstPrime.calculateNextPrimeIfNeeded();
                    ApiNode newApiNode = ApiNode.builder().prevMatrixNode(lastTransition).valueLimit(lastTransition.valueLimit.multiply(next.getValue())).firstPrime(next).nextMatrixNode(null).build();
                    ApiNode.setLastApiNode(newApiNode);
                    lastTransition.nextMatrixNode = newApiNode;
                    lastTransition = newApiNode;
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
    }

    private void generateAndSortBodies() {
        generatedBodies.clear();

        BodyNode bodyProvider = smallestExtendableBodyNode;
        while (bodyProvider != nextBodyNode) {
            List<Body> newBodies = bodyProvider.generateBodiesForBodyNode(valueLimit);
            newBodies.forEach(this::addGeneratedBody);
            bodyProvider = bodyProvider.getLargerBodyNode();
        }

        nextBodyNodeActivationCheck();

        for (Body generatedBody : generatedBodies) {
            largestActiveBody.setNextActiveBody(generatedBody);
            generatedBody.setPrevActiveBody(largestActiveBody);
            largestActiveBody = generatedBody;
            generatedBody.getParent().getSuperiorOffSprings().add(generatedBody.getBodyNode());
            generatedBody.getBodyNode().increaseActiveOffspringCounter();
            generatedBody.getBodyNode().setLastActiveBody(generatedBody);
        }

        while (smallestExtendableBodyNode.hasBodyNodeExceededExtensionLimit()) {
            smallestExtendableBodyNode = smallestExtendableBodyNode.getLargerBodyNode();
        }

        if (this instanceof ApiNode && nextMatrixNode != null && smallestProviderBodyNode.equals(largestExtendableBodyNode)) {
            log.info("NOW {}", this);
        }
    }

    private void addGeneratedBody(Body body) {
        Body floor = generatedBodies.floor(body);
        Body limit = floor != null ? floor : largestActiveBody;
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
        discardedBody.getParent().getDiscardedOffSprings().add(discardedBody.getBodyNode());
        if (superiorBody.getBodyNode().getBodyNodeId() < discardedBody.getBodyNode().getBodyNodeId()) {
            discardedBody.setExtendable(false);
            discardedBody.getParent().deactivate();
        }
    }

    private void nextBodyNodeActivationCheck() {

        ScientificNumber joiningParentValueLimit = valueLimit.divide(nextBodyNode.getValue());
        Body joiningBody = prevMatrixNode.getSmallestActiveBody();
        while (joiningBody != null) {
            if (joiningBody.getValue().isBiggerThan(joiningParentValueLimit)) {
                joiningBody = null;
                break;
            } else {
                if (!joiningBody.isExtendable()) {
                    joiningBody = joiningBody.getNextActiveBody();
                } else {
                    if (!isParentBodyNodeIsSuitableForBodyNode(joiningBody.getBodyNode(), nextBodyNode)) {
                        nextBodyNode.createBody(joiningBody);
                        joiningBody.getDiscardedOffSprings().add(nextBodyNode);
                        joiningBody.deactivate();
                        joiningBody = joiningBody.getNextActiveBody();
                    } else {
                        break;
                    }
                }
            }
        }

        if (joiningBody != null) {
            ScientificNumber joiningValue = joiningBody.getValue().multiply(nextBodyNode.getValue());
            log.debug("Joining at {},joiningValue {}, valueLimit {}", this, joiningValue, valueLimit);
            if (joiningValue.isNotBiggerThan(valueLimit)) {
                nextBodyNode.setBodyNodeLimitBody(nextBodyNode.createBody(joiningBody));
                addGeneratedBody(nextBodyNode.getBodyNodeLimitBody());
                createNextBodyNode();
                List<Body> newBodies = largestExtendableBodyNode.generateBodiesForBodyNode(valueLimit);
                newBodies.forEach(this::addGeneratedBody);
            }
        }
    }

    public abstract boolean isParentBodyNodeIsSuitableForBodyNode(BodyNode parentCandidate, BodyNode offspringCandidate);


    protected void extendMatrix(ScientificNumber matrixExtensionLimit) {
        this.valueLimit = matrixExtensionLimit;
        if (prevMatrixNode != null) {
            ScientificNumber extensionLimit = matrixExtensionLimit.divide(getSmallestExtendableBodyNode().getValue());
            if (extensionLimit.isBiggerThan(prevMatrixNode.largestActiveBody.getValue())) {prevMatrixNode.extendMatrix(extensionLimit);}
            generateAndSortBodies();
            apiNodeCreationCheck();
        }  else {
            extendFirstMatrixNode(matrixExtensionLimit);
        }
    }

    private void extendFirstMatrixNode(ScientificNumber matrixExtensionLimit) {
        while (nextBodyNode.getSmallerBodyNode().getValue().isSmallerThan(matrixExtensionLimit)) {
            createNextBodyNode();
            largestActiveBody.setNextActiveBody(Body.builder().bodyNode(largestExtendableBodyNode).parent(null).value(largestExtendableBodyNode.getValue())
                    .factor(largestExtendableBodyNode.getFactor()).prevActiveBody(largestActiveBody).build());
            largestActiveBody = largestActiveBody.getNextActiveBody();
            largestExtendableBodyNode.increaseActiveOffspringCounter();
            largestExtendableBodyNode = null;
        }
    }

    public List<Body> getDeactivatedBodies() {
        List<Body> deactivatedBodies = new ArrayList<>();
        if (smallestActiveBody == firstActiveBody) {
            return deactivatedBodies;
        }
        Body walker = firstActiveBody;


        while (walker != null && !walker.equals(smallestActiveBody)) {
            deactivatedBodies.add(walker);
            walker = walker.getNextActiveBody();
        }

        return deactivatedBodies;
    }
    public List<Body> getActiveBodies() {
        List<Body> activeBodies = new ArrayList<>();

        Body walker = smallestActiveBody;

        while (walker != null) {
            activeBodies.add(walker);
            walker = walker.getNextActiveBody();
        }
        return activeBodies;
    }
}
