package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

@Getter
@Setter
@SuperBuilder
@Slf4j
public abstract class MatrixNode {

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
    public void generateBodies() {

        generatedBodies.clear();

        //log.debug("GENERATING BODIES AT {}", this);
        if (isNextBodyNodeReadyToJoin()) {
            //log.debug("joining new bodyNode {} at {} generatedBodies: {}", nextBodyNode, this, generatedBodies);
            generatedBodies.add(nextBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
            //log.debug("2joining new bodyNode {} at {} generatedBodies: {}", nextBodyNode, this, generatedBodies);
            createNextBodyNode();
            //log.debug("3joining new bodyNode {} at {} generatedBodies: {}", nextBodyNode, this, generatedBodies);
            generatedBodies.addAll(largestExtendableBodyNode.generateBodiesForBodyNode(valueLimit));
            //log.debug("4joining new bodyNode {} at {} generatedBodies: {}", nextBodyNode, this, generatedBodies);
        }

        BodyNode bodyProvider = getSmallestExtendableBodyNode();
        while (bodyProvider != nextBodyNode) {
            //log.debug("generating bodies for bodyNode {} at {}", bodyProvider, this);
            generatedBodies.addAll(bodyProvider.generateBodiesForBodyNode(valueLimit));
            bodyProvider = bodyProvider.getLargerBodyNode();
        }

        //log.debug(" generating bodies at {} - {}", this, generatedBodies);
        Set<Body> discardedBodies = new HashSet<>();
        for (Body generatedBody : generatedBodies) {

            if (generatedBody.getFactor().isBiggerThan(limitBody.getFactor())) {

                if (generatedBody.getBodyNode().getSmallestActiveBody() == null) {
                    generatedBody.getBodyNode().setSmallestActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                    //log.info("  New Recorder: {}", generatedBody);
                } else {
                    //log.info("  Recorder: {}, prev: {}", generatedBody, generatedBody.getBodyNode().getLargestActiveBody());
                    generatedBody.getBodyNode().getLargestActiveBody().setNextActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                }
                generatedBody.getParentNodeConnection().setHasActiveOffspring(true);
                limitBody = generatedBody;
            } else {
                //log.info("  Discarded: {} limit: {}", generatedBody, limitBody.getFactor());
                generatedBody.getBodyNode().getDiscardedOffsprings().add(generatedBody);
                discardedBodies.add(generatedBody);
                //if (generatedBody.getBodyNode().isExtendable()) {
                    //log.info("bodyNode {} is not extendable", generatedBody.getBodyNode());
                    /*
                    if (nextPnc != null) {
                        nextPnc.getParentBodyProvider().getOffSpringPncs().remove(nextPnc);
                        nextPnc = null;
                    }
                     */
                //}
            }
        }

        discardedBodies.forEach((Body discardedBody) -> {generatedBodies.remove(discardedBody);});

        if (this.equals(ApiNode.getLastApiNode())) {
            TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
            if (largestExtendableBodyNode.getBodyNodeId() > transitionNode.getTransitionFrom()) {
                ApiNode.builder().build().create();
                nextMatrixNode.extendMatrix(nextMatrixNode.valueLimit);
            }
        }
    }

    public void generateBodiesForFirstMatrixNode() {
        while (limitBody.getValue().isSmallerThan(valueLimit)) {
            BodyNode bodyProvider = limitBody.getBodyNode().getLargerBodyNode();
            limitBody = Body.builder().bodyNode(bodyProvider).parent(null).value(bodyProvider.getValue())
                    .factor(bodyProvider.getFactor()).build();
            bodyProvider.setSmallestActiveBody(limitBody);
            bodyProvider.setLargestActiveBody(limitBody);
        }
    }

    protected boolean isJoiningPncCreated() {
        if (nextBodyNode.getNextActiveParentNodeConnection() == null) {
            BodyNode smallestSuitableBodyProvider = prevMatrixNode.smallestProviderBodyNode;
            //log.debug(" 1 smallestSuitableBodyProvider: {}", smallestSuitableBodyProvider);
            while (smallestSuitableBodyProvider != null) {
                if (isParentBodyNodeIsSuitableForNextBodyNode(smallestSuitableBodyProvider)) {
                    if (smallestSuitableBodyProvider.getSmallestActiveBody() != null) {
                        nextBodyNode.setFirstPnc(ParentNodeConnection.builder().localNode(nextBodyNode).parentBodyProvider(smallestSuitableBodyProvider).prevPnc(null).build());
                        nextBodyNode.setNextActiveParentNodeConnection(nextBodyNode.getFirstPnc());
                        smallestSuitableBodyProvider.getOffSpringPncs().add(nextBodyNode.getFirstPnc());
                        //log.debug(" 2 smallestSuitableBodyProvider: {}", smallestSuitableBodyProvider);
                        //log.debug(" nextBodyNode pcn create: {}", nextBodyNode.getFirstPnc());
                        return true;
                    }
                    break;
                } else {
                    //TODO
                    /*
                    if (smallestSuitableBodyProvider.getOffSpringPncs().isEmpty()) {
                        smallestSuitableBodyProvider.getParentNode().setSmallestActiveBodyNode(smallestSuitableBodyProvider.getLargerBodyNode());
                    }

                     */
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
            //log.debug("nextBodyNode.getNextActiveParentNodeConnection().getJoiningParentBody(): {}", nextBodyNode.getNextActiveParentNodeConnection().getJoiningParentBody());
            if (nextBodyNode.getNextActiveParentNodeConnection().getJoiningParentBody() != null) {
                return true;
            } else if (nextBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getSmallestActiveBody() != null) {
                    nextBodyNode.getNextActiveParentNodeConnection().setJoiningParentBody(nextBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getSmallestActiveBody());
                    return true;
            }
        }
        return false;
    }

    protected boolean isNextBodyNodeReadyToJoin() {

        //log.debug("nextBodyNode.getNextActiveParentNodeConnection(): {}", nextBodyNode.getNextActiveParentNodeConnection());
        if (isJoiningParentBodyCreated()) {
            ScientificNumber joiningValue = nextBodyNode.getNextActiveParentNodeConnection().calculateJoiningValue();
            //log.debug("joiningValue: {}", joiningValue);
            if (joiningValue.isNotBiggerThan(valueLimit)) {
                nextBodyNode.setSmallestActiveParentNodeConnection(nextBodyNode.getNextActiveParentNodeConnection());
                nextBodyNode.setLargeestActiveParentNodeConnection(nextBodyNode.getNextActiveParentNodeConnection());
                nextBodyNode.getSmallestActiveParentNodeConnection().createBody(nextBodyNode.getNextActiveParentNodeConnection().getJoiningParentBody());
                nextBodyNode.setNextActiveParentNodeConnection(null);
                return true;
            } else {
                return false;
            }
        }
        return false;
    }

    protected abstract boolean isParentBodyNodeIsSuitableForNextBodyNode(BodyNode parentCandidate);


    protected void extendMatrix(ScientificNumber matrixExtensionLimit) {
        this.valueLimit = matrixExtensionLimit;

        if (prevMatrixNode != null) {
            ScientificNumber extensionLimit = matrixExtensionLimit.divide(getSmallestExtendableBodyNode().getValue());
            if (extensionLimit.isBiggerThan(prevMatrixNode.limitBody.getValue())) {
                prevMatrixNode.extendMatrix(extensionLimit);
            }
            generateBodies();
        }  else {
            while (nextBodyNode.getSmallerBodyNode().getValue().isSmallerThan(matrixExtensionLimit)) {
                createNextBodyNode();
                largestExtendableBodyNode = null;
            }
            generateBodiesForFirstMatrixNode();
            if (this.equals(ApiNode.getLastApiNode())) {
                TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
                if (nextBodyNode.getSmallerBodyNode().getBodyNodeId() > transitionNode.getTransitionFrom()) {
                    ApiNode.builder().build().create();
                    nextMatrixNode.extendMatrix(nextMatrixNode.valueLimit);
                }
            }
        }
    }
}
