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
            //log.debug("  nextBodyNodeActivationCheck SHOULD join, getLastCreatedBody: {} larger than factorLimit: {}, generatedBodies: {}", nextBodyNode.getLastCreatedBody(), factorLimit, generatedBodies);
            //log.debug(" @@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
            createNextBodyNode();
            generatedBodies.addAll(largestActiveBodyNode.generateBodiesForBodyNode(valueLimit));
            //log.debug(" ####################################### {}", largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
            //log.debug(" generatedBodies {}", generatedBodies);
        }

        BodyNode bodyProvider = getSmallestExtendableBodyNode();
        log.debug(" generating Bodies for {}", this);
        //log.debug(" 1 limitBody {}", limitBody);
        //log.debug(" 1 bodyList {}", getActiveBodies());
        while (bodyProvider != nextBodyNode) {
            //log.debug(" bodyProvider {}", bodyProvider);
            generatedBodies.addAll(bodyProvider.generateBodiesForBodyNode(valueLimit));
            bodyProvider = bodyProvider.getLargerBodyNode();
        }

        //log.debug(" 2 limitBody {}", limitBody);
        //log.debug(" 2 bodyList {}", getActiveBodies());

        //log.debug("Generated {} bodies", generatedBodies);
            //log.info("getLargestBody {}", limitBody);

        for (Body generatedBody : generatedBodies) {
            if (generatedBody.getFactor().isBiggerThan(limitBody.getFactor())) {
                //limitBody.setLargerBody(generatedBody);
                //generatedBody.setSmallerBody(limitBody);
                //generatedBody.setOffspringState(OffspringState.SUPERIOR_OFFSPRING);
                //generatedBody.getParent().getActtiveOffsprings().add(generatedBody);
                if (generatedBody.getBodyNode().getSmallestActiveBody() == null) {
                    generatedBody.getBodyNode().setSmallestActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                    log.debug(" first activeOffspring Found for bodyNode: {}", generatedBody);
                } else {
                    generatedBody.getBodyNode().getLargestActiveBody().setNextActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                    log.debug(" next activeOffspring Found: {}", generatedBody);
                }
                generatedBody.getParentNodeConnection().setHasActiveOffspring(true);
                //generatedBody.getParentNodeConnection().increaseActiveBodyCounter();
                    //log.debug("counter for {} - {}", generatedBody.getBodyNode(), generatedBody.getBodyNode().getActiveOffspringCounter());
                limitBody = generatedBody;
            } else {
                //generatedBody.setOffspringState(OffspringState.DEADEND_OFFSPRING);
                generatedBody.getBodyNode().getDiscardedOffsprings().add(generatedBody);
                log.debug(" discardedOffspring Found: {}", generatedBody);
                /*
                if (limitBody.getBodyNode().getBodyNodeId() > generatedBody.getBodyNode().getBodyNodeId()) {
                    generatedBody.getBodyNode().setNextPncAllowed(false);
                    //log.debug("isNodeExtendable: {}", isNodeExtendable);
                }

                 */
            }
        }
        //log.debug(" 3 limitBody {}", limitBody);
        //log.debug(" 3 bodyList {}", getActiveBodies());

        //log.debug(" {} @@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ {}", largestActiveBodyNode, largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
        if (this.equals(ApiNode.getLastApiNode())) {
            TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
            if (largestActiveBodyNode.getBodyNodeId() > transitionNode.getTransitionFrom()) {
                //log.debug("ApiNode.create() - creating new ApiNode");
                log.debug(" 1 ApiNode.create() - creating new ApiNode");
                ApiNode.builder().build().create();
                nextMatrixNode.extendMatrix(nextMatrixNode.valueLimit);
            }
        }
        //log.debug(" {} &&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&", largestActiveBodyNode, largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
    }

    public void generateBodiesForFirstMatrixNode() {
        while (limitBody.getValue().isSmallerThan(valueLimit)) {
            BodyNode bodyProvider = limitBody.getBodyNode().getLargerBodyNode();
            limitBody.setLargerBody(Body.builder().bodyNode(bodyProvider).parent(null).value(bodyProvider.getValue())
                    .factor(bodyProvider.getFactor()).smallerBody(limitBody).largerBody(null).build());
            limitBody = limitBody.getLargerBody();
            bodyProvider.setSmallestActiveBody(limitBody);
            //log.debug("limitBody updated: {}", limitBody);
        }
    }

    protected boolean isNextBodyNodeReadyToJoin() {
        //log.debug(" nextBodyNodeActivationCheck {}, valueLimit: {}", nextBodyNode, valueLimit);
            createJoiningParentBody();
            //log.debug(" nextBodyNodeActivationCheck PNC: {} -> {}", nextBodyNode.getNextActiveParentNodeConnection(), nextBodyNode.getJoiningParentBody());


        if (nextBodyNode.getJoiningParentBody() != null) {
            ScientificNumber joiningValue = nextBodyNode.calculateJoiningValue();
            //log.debug(" nextBodyNodeActivationCheck nextBodyNodeSmallestParentBody: {} -> joiningValue: {}", nextBodyNode.getJoiningParentBody(), joiningValue);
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
                        ParentNodeConnection pnc = ParentNodeConnection.builder().localNode(nextBodyNode).parentBodyProvider(smallestSuitableBodyProvider).prevPnc(null).build();
                        nextBodyNode.setNextActiveParentNodeConnection(pnc);
                        smallestSuitableBodyProvider.getOffSpringPncs().add(pnc);
                        //log.debug(" nextBodyNodeActivationCheck created PNC: {}", nextBodyNode.getNextActiveParentNodeConnection());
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
        log.debug(" matrixExtensionLimit {} at: {}", matrixExtensionLimit, this);
        this.valueLimit = matrixExtensionLimit;

        if (prevMatrixNode != null) {

            ScientificNumber extensionLimit = matrixExtensionLimit.divide(getSmallestExtendableBodyNode().getValue());
            log.debug(" extensionLimit {} at: {}", extensionLimit, this);

            if (extensionLimit.isBiggerThan(prevMatrixNode.limitBody.getValue())) {
                log.debug("prevMatrixNode.limitBody.getFactor()) PRE {}", prevMatrixNode.limitBody.getFactor());
                prevMatrixNode.extendMatrix(extensionLimit);
            }

            generateBodies();

        }  else {
            log.debug("Creating new BodyNodes at p0: {}, largestActiveBodyNode.getFactor(): {}", matrixExtensionLimit, largestActiveBodyNode.getFactor());
            while (largestActiveBodyNode.getValue().isSmallerThan(matrixExtensionLimit)) {
                createNextBodyNode();
            }
            generateBodiesForFirstMatrixNode();

            if (this.equals(ApiNode.getLastApiNode())) {
                TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
                if (largestActiveBodyNode.getBodyNodeId() > transitionNode.getTransitionFrom()) {
                    log.debug(" 2 ApiNode.create() - creating new ApiNode");
                    ApiNode.builder().build().create();
                    nextMatrixNode.extendMatrix(nextMatrixNode.valueLimit);
                }
            }
        }
        //log.debug("limitBody: {}, factorLimit: {}", limitBody, factorLimit);
    }

    public BodyNode getSmallestExtendableBodyNode() {
        BodyNode walker = smallestActiveBodyNode;
        while (walker != null && !walker.isExtendableFromBottom()) {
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
