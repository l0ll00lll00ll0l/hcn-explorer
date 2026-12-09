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

    protected MatrixNode prevMatrixNode;
    protected MatrixNode nextMatrixNode;
    protected Integer tempId;
    protected Body smallestActiveBody;
    protected Body limitBody;
    protected BodyNode nextBodyNode;
    protected BodyNode smallestActiveBodyNode;
    protected BodyNode largestActiveBodyNode;
    protected Prime firstPrime;
    protected ScientificNumber valueLimit;
    private final TreeSet<Body> generatedBodies = new TreeSet<>();

    public BodyNode getBodyNode(int bodyNodeId) {
        if (bodyNodeId < smallestActiveBodyNode.getBodyNodeId()) {return null;}
        BodyNode walker = smallestActiveBodyNode;
        while (walker != null && walker.getBodyNodeId() < bodyNodeId) {walker = walker.getLargerBodyNode();}
        return walker;
    }

    protected abstract void provideNextBodyNode();
    protected abstract void createNextBodyNode();
    public abstract String GUItabName();
    public void generateBodies() {

        generatedBodies.clear();

        if (isNextBodyNodeReadyToJoin()) {
            generatedBodies.add(nextBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
            createNextBodyNode();
            generatedBodies.addAll(largestActiveBodyNode.generateBodiesForBodyNode(valueLimit));
        }

        BodyNode bodyProvider = getSmallestExtendableBodyNode();
        while (bodyProvider != nextBodyNode) {
            generatedBodies.addAll(bodyProvider.generateBodiesForBodyNode(valueLimit));
            bodyProvider = bodyProvider.getLargerBodyNode();
        }

        for (Body generatedBody : generatedBodies) {
            if (generatedBody.getFactor().isBiggerThan(limitBody.getFactor())) {
                if (generatedBody.getBodyNode().getSmallestActiveBody() == null) {
                    generatedBody.getBodyNode().setSmallestActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                } else {
                    generatedBody.getBodyNode().getLargestActiveBody().setNextActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                }
                generatedBody.getParentNodeConnection().setHasActiveOffspring(true);
                limitBody = generatedBody;
            } else {
                generatedBody.getBodyNode().getDiscardedOffsprings().add(generatedBody);
                if (generatedBody.getBodyNode().isExtendable()) {
                    log.info("bodyNode {} is not extendable", generatedBody.getBodyNode());
                    /*
                    if (nextPnc != null) {
                        nextPnc.getParentBodyProvider().getOffSpringPncs().remove(nextPnc);
                        nextPnc = null;
                    }
                     */
                }
            }
        }
        if (this.equals(ApiNode.getLastApiNode())) {
            TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
            if (largestActiveBodyNode.getBodyNodeId() > transitionNode.getTransitionFrom()) {
                ApiNode.builder().build().create();
                nextMatrixNode.extendMatrix(nextMatrixNode.valueLimit);
            }
        }
    }

    public void generateBodiesForFirstMatrixNode() {
        while (limitBody.getValue().isSmallerThan(valueLimit)) {
            BodyNode bodyProvider = limitBody.getBodyNode().getLargerBodyNode();
            limitBody.setLargerBody(Body.builder().bodyNode(bodyProvider).parent(null).value(bodyProvider.getValue())
                    .factor(bodyProvider.getFactor()).smallerBody(limitBody).largerBody(null).build());
            limitBody = limitBody.getLargerBody();
            bodyProvider.setSmallestActiveBody(limitBody);
        }
    }

    protected boolean isNextBodyNodeReadyToJoin() {
        createJoiningParentBody();
        if (nextBodyNode.getJoiningParentBody() != null) {
            ScientificNumber joiningValue = nextBodyNode.calculateJoiningValue();
            if (joiningValue.isNotBiggerThan(valueLimit)) {
                nextBodyNode.setSmallestActiveParentNodeConnection(nextBodyNode.getNextActiveParentNodeConnection());
                nextBodyNode.setLargeestActiveParentNodeConnection(nextBodyNode.getNextActiveParentNodeConnection());
                nextBodyNode.setNextActiveParentNodeConnection(null);
                nextBodyNode.getSmallestActiveParentNodeConnection().createBody(nextBodyNode.getJoiningParentBody());
                return true;
            } else {
                return false;
            }
        }
        return false;
    }

    protected void createJoiningParentBody() {
        if (nextBodyNode.getNextActiveParentNodeConnection() == null) {
            BodyNode smallestSuitableBodyProvider = prevMatrixNode.smallestActiveBodyNode;
            while (smallestSuitableBodyProvider != null) {
                if (isParentBodyNodeIsSuitableForNextBodyNode(smallestSuitableBodyProvider)) {
                    if (smallestSuitableBodyProvider.getSmallestActiveBody() != null) {
                        nextBodyNode.setFirstPnc(ParentNodeConnection.builder().localNode(nextBodyNode).parentBodyProvider(smallestSuitableBodyProvider).prevPnc(null).build());;
                        nextBodyNode.setNextActiveParentNodeConnection(nextBodyNode.getFirstPnc());
                        smallestSuitableBodyProvider.getOffSpringPncs().add(nextBodyNode.getFirstPnc());
                    }
                    break;
                } else {
                    smallestSuitableBodyProvider = smallestSuitableBodyProvider.getLargerBodyNode();
                }
            }
        }
        if (nextBodyNode.getNextActiveParentNodeConnection() != null) {
            nextBodyNode.setJoiningParentBody(nextBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getSmallestActiveBody());
        }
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
            while (largestActiveBodyNode.getValue().isSmallerThan(matrixExtensionLimit)) {
                createNextBodyNode();
            }
            generateBodiesForFirstMatrixNode();
            if (this.equals(ApiNode.getLastApiNode())) {
                TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
                if (largestActiveBodyNode.getBodyNodeId() > transitionNode.getTransitionFrom()) {
                    ApiNode.builder().build().create();
                    nextMatrixNode.extendMatrix(nextMatrixNode.valueLimit);
                }
            }
        }
    }

    public BodyNode getSmallestExtendableBodyNode() {
        BodyNode walker = smallestActiveBodyNode;
        while (walker != null && !walker.isExtendable()) {
            walker = walker.getLargerBodyNode();
        }
        return walker;
    }

    public abstract boolean isBodySuitableForBodyNode(Body previousParentBody, BodyNode bodyNode);
    public List<Body> getActiveBodies(){
        List<Body> activeBodies = new ArrayList<>();
        Body walker = smallestActiveBody;
        while (walker != null) {
            activeBodies.add(walker);
            walker = walker.getLargerBody();
        }
        return activeBodies;
    }

    public BodyNode getSmallestBodyNodeWithRecorderOffspring() {
        BodyNode walker = smallestActiveBodyNode;
        while (walker != null) {
            if (walker.getSmallestActiveBody() != null) {
                return walker;
            }
            walker = walker.getLargerBodyNode();
        }
        return null;
    }

    public TreeSet<Body> getAllMatrixNodeBodies() {
        TreeSet<Body> allBodies = new TreeSet<>();
        BodyNode activeBodyNode = smallestActiveBodyNode;
        while (activeBodyNode != null) {
            allBodies.addAll(activeBodyNode.GUIgetActiveBodies());
            allBodies.addAll(activeBodyNode.getDiscardedOffsprings());
            activeBodyNode = activeBodyNode.getLargerBodyNode();
        }
        return allBodies;
    }

    public List<BodyNode> GUIgetActiveBodyNodes() {
        List<BodyNode> activeBodyNodes = new ArrayList<>();
        BodyNode walker = smallestActiveBodyNode;
        while (walker != largestActiveBodyNode) {
            activeBodyNodes.add(walker);
            walker = walker.getLargerBodyNode();
        }
        activeBodyNodes.add(largestActiveBodyNode);
        return activeBodyNodes;
    }
}
