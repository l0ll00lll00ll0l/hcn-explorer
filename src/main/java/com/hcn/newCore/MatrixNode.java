package com.hcn.newCore;

import lombok.Builder;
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
    protected ScientificNumber factorLimit;
    private final TreeSet<Body> generatedBodies = new TreeSet<>();

    public BodyNode getBodyNode(int bodyNodeId) {
        if (bodyNodeId < smallestActiveBodyNode.getBodyNodeId()) {return null;}
        BodyNode walker = smallestActiveBodyNode;
        while (walker != null && walker.getBodyNodeId() < bodyNodeId) {walker = walker.getLargerBodyNode();}
        return walker;
    }

    protected abstract void provideNextBodyNode();
    protected abstract void createNextBodyNode();
    public void generateBodies() {

        generatedBodies.clear();

        BodyNode bodyProvider = getSmallestExtendableBodyNode();
        //log.debug(" generating Bodies for {}", this);
        //log.debug(" 1 limitBody {}", limitBody);
        //log.debug(" 1 bodyList {}", getActiveBodies());
        while (bodyProvider != nextBodyNode) {
            //log.debug(" bodyProvider {}", bodyProvider);
            generatedBodies.addAll(bodyProvider.generateBodiesForBodyNode(factorLimit));
            bodyProvider = bodyProvider.getLargerBodyNode();
        }

        //log.debug(" 2 limitBody {}", limitBody);
        //log.debug(" 2 bodyList {}", getActiveBodies());

        if (isNextBodyNodeReadyToJoin()) {
            generatedBodies.add(nextBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
            //log.debug("  nextBodyNodeActivationCheck SHOULD join, getLastCreatedBody: {} larger than factorLimit: {}, generatedBodies: {}", nextBodyNode.getLastCreatedBody(), factorLimit, generatedBodies);
            //log.debug(" @@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@");
            createNextBodyNode();
            generatedBodies.addAll(largestActiveBodyNode.generateBodiesForBodyNode(factorLimit));
            //log.debug(" ####################################### {}", largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
            //log.debug(" generatedBodies {}", generatedBodies);
        }

        //log.debug("Generated {} bodies", generatedBodies);
            //log.info("getLargestBody {}", limitBody);

        for (Body generatedBody : generatedBodies) {
            if (generatedBody.getFactor().isBiggerThan(limitBody.getFactor())) {
                limitBody.setLargerBody(generatedBody);
                generatedBody.setSmallerBody(limitBody);
                generatedBody.setOffspringState(OffspringState.SUPERIOR_OFFSPRING);
                generatedBody.getParent().getActtiveOffsprings().add(generatedBody);
                if (generatedBody.getBodyNode().getSmallestActiveBody() == null) {
                    generatedBody.getBodyNode().setSmallestActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                } else {
                    generatedBody.getBodyNode().getLargestActiveBody().setNextActiveBody(generatedBody);
                    generatedBody.getBodyNode().setLargestActiveBody(generatedBody);
                }
                generatedBody.getParentNodeConnection().increaseActiveBodyCounter();
                    //log.debug("counter for {} - {}", generatedBody.getBodyNode(), generatedBody.getBodyNode().getActiveOffspringCounter());
                limitBody = generatedBody;
            } else {
                generatedBody.setOffspringState(OffspringState.DEADEND_OFFSPRING);
                generatedBody.getBodyNode().getDiscardedOffsprings().add(generatedBody);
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
                ApiNode.builder().build().create();
                //log.debug(" {} ####################################", largestActiveBodyNode, largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
                nextMatrixNode.extendMatrix(nextMatrixNode.nextMatrixNode.factorLimit.divide(nextMatrixNode.nextMatrixNode.getSmallestActiveBodyNode().getFactor()));
            }
        }
        //log.debug(" {} &&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&&", largestActiveBodyNode, largestActiveBodyNode.getSmallestActiveParentNodeConnection().getLimitBody());
    }

    public void generateBodiesForFirstMatrixNode() {
        while (limitBody.getFactor().isSmallerThan(factorLimit)) {
            BodyNode bodyProvider = limitBody.getBodyNode().getLargerBodyNode();
            limitBody.setLargerBody(Body.builder().bodyNode(bodyProvider).parent(null).value(bodyProvider.getValue())
                    .factor(bodyProvider.getFactor()).smallerBody(limitBody).largerBody(null).build());
            limitBody = limitBody.getLargerBody();
            bodyProvider.setSmallestActiveBody(limitBody);
            //log.debug("limitBody updated: {}", limitBody);
        }
    }

    protected boolean isNextBodyNodeReadyToJoin() {
        //log.debug(" nextBodyNodeActivationCheck {}, factorLimit: {}", nextBodyNode, factorLimit);
        if (nextBodyNode.getNextActiveParentNodeConnection() == null) {

            BodyNode smallestSuitableBodyProvider = prevMatrixNode.smallestActiveBodyNode;
            while (smallestSuitableBodyProvider != null) {
                if (isParentBodyNodeIsSuitableForNextBodyNode(smallestSuitableBodyProvider)) {
                    if (smallestSuitableBodyProvider.getSmallestActiveBody() != null) {
                        ParentNodeConnection pnc = ParentNodeConnection.builder().localNode(nextBodyNode).parentBodyProvider(smallestSuitableBodyProvider).prevPnc(null).build();
                        nextBodyNode.setNextActiveParentNodeConnection(pnc);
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
            //log.debug(" nextBodyNodeActivationCheck PNC: {} -> {}", nextBodyNode.getNextActiveParentNodeConnection(), nextBodyNode.getJoiningParentBody());
        }

        if (nextBodyNode.getJoiningParentBody() != null) {
            ScientificNumber joiningFactor = nextBodyNode.getJoiningParentBody().getFactor().multiply(nextBodyNode.getFactor());
            //log.debug(" nextBodyNodeActivationCheck nextBodyNodeSmallestParentBody: {} -> joiningFactor: {}", nextBodyNode.getJoiningParentBody(), joiningFactor);
            if (joiningFactor.isNotBiggerThan(factorLimit)) {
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

    protected abstract boolean isParentBodyNodeIsSuitableForNextBodyNode(BodyNode parentCandidate);


    protected void extendMatrix(ScientificNumber matrixExtensionLimit) {
        //log.debug(" matrixExtensionLimit {} at: {}", matrixExtensionLimit, this);
        this.factorLimit = matrixExtensionLimit;

        if (prevMatrixNode != null) {

            ScientificNumber extensionLimit = matrixExtensionLimit.divide(getSmallestExtendableBodyNode().getFactor());
            //log.debug(" extensionLimit {} at: {}", extensionLimit, this);

            if (extensionLimit.isBiggerThan(prevMatrixNode.limitBody.getFactor())) {
                //log.debug("prevMatrixNode.limitBody.getFactor()) PRE {}", prevMatrixNode.limitBody.getFactor());
                prevMatrixNode.extendMatrix(extensionLimit);
            }

            generateBodies();

        }  else {
            //log.debug("Creating new BodyNodes at p0: {}, largestActiveBodyNode.getFactor(): {}", matrixExtensionLimit, largestActiveBodyNode.getFactor());
            while (largestActiveBodyNode.getFactor().isSmallerThan(matrixExtensionLimit)) {
                createNextBodyNode();
            }
            generateBodiesForFirstMatrixNode();

            if (this.equals(ApiNode.getLastApiNode())) {
                TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
                if (largestActiveBodyNode.getBodyNodeId() > transitionNode.getTransitionFrom()) {
                    //log.debug("ApiNode.create() - creating new ApiNode");
                    ApiNode.builder().build().create();
                    nextMatrixNode.extendMatrix(nextMatrixNode.nextMatrixNode.factorLimit.divide(nextMatrixNode.nextMatrixNode.getSmallestActiveBodyNode().getFactor()));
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
}
