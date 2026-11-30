package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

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
    @Builder.Default
    protected Body joiningParent = null;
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
        //log.debug(" generateBodies limitBody {}", limitBody);
        if (isNextBodyNodeReadyToJoin()) {
            //log.debug("  nextBodyNodeActivationCheck SHOULD join, getLastCreatedBody: {} larger than factorLimit: {}", nextBodyNode.getLastCreatedBody(), factorLimit);
            nextBodyNode.createBody(joiningParent);
            generatedBodies.add(nextBodyNode.getLastCreatedBody());
            createNextBodyNode();

        }

            BodyNode bodyProvider = smallestActiveBodyNode;
            //log.info(" limitBody {}", limitBody);
            while (bodyProvider != nextBodyNode) {
                //log.info(" bodyProvider {}", bodyProvider);
                if (bodyProvider.isExtendable()){
                    generatedBodies.addAll(bodyProvider.generateBodies(factorLimit));
                }
                bodyProvider = bodyProvider.getLargerBodyNode();
            }

            //log.info("Generated {} bodies", generatedBodies);
            //log.info("getLargestBody {}", limitBody);

            ScientificNumber oldFactorLimit = limitBody.getFactor();
            for (Body generatedBody : generatedBodies) {
                if (generatedBody.getFactor().isBiggerThan(limitBody.getFactor())) {
                    limitBody.setLargerBody(generatedBody);
                    generatedBody.setSmallerBody(limitBody);
                    generatedBody.setOffspringState(OffspringState.SUPERIOR_OFFSPRING);
                    generatedBody.getParent().getActtiveOffsprings().add(generatedBody);
                    generatedBody.getBodyNode().increaseActiveOffspringCounter();
                    //log.debug("counter for {} - {}", generatedBody.getBodyNode(), generatedBody.getBodyNode().getActiveOffspringCounter());
                    limitBody = generatedBody;
                } else {
                    generatedBody.setOffspringState(OffspringState.DEADEND_OFFSPRING);
                    if (limitBody.getBodyNode().getBodyNodeId() > generatedBody.getBodyNode().getBodyNodeId()) {
                        //log.debug("smallestActiveBodyNode shift:{} ended: {}", limitBody, generatedBody);
                        generatedBody.getBodyNode().setExtendable(false);
                    }
                }
            }
    }

    public void generateBodiesForFirstMatrixNode() {
        while (limitBody.getFactor().isSmallerThan(factorLimit)) {
            BodyNode bodyProvider = limitBody.getBodyNode().getLargerBodyNode();
            bodyProvider.setLastCreatedBody(Body.builder().bodyNode(bodyProvider).parent(null).value(bodyProvider.getValue())
                    .factor(bodyProvider.getFactor()).smallerBody(limitBody).largerBody(null).build());
            limitBody.setLargerBody(bodyProvider.getLastCreatedBody());
            limitBody = limitBody.getLargerBody();
            bodyProvider.increaseActiveOffspringCounter();
            //log.debug("limitBody updated: {}", limitBody);
        }
    }

    protected boolean isNextBodyNodeReadyToJoin() {
        //log.debug("  nextBodyNodeActivationCheck {}, factorLimit: {}, joiningParent: {}", nextBodyNode, factorLimit, joiningParent);
        if (joiningParent == null) {
            joiningParent = prevMatrixNode.smallestActiveBody;
        }

        while (joiningParent != null && !isParentBodyNodeIsSuitableForNextBodyNode(joiningParent)) {
            //log.debug("   skipping joinParent: {}", joiningParent);
            joiningParent = joiningParent.getLargerBody();
        }

        if (joiningParent != null) {
            //log.debug("   joiningParent candidate: {}", joiningParent);
            ScientificNumber joiningFactor = nextBodyNode.getFactor().multiply(joiningParent.getFactor());
            //log.debug("   joiningParent candidate: {}, joiningFactor: {}", joiningParent, joiningFactor);
            if (joiningFactor.isNotBiggerThan(factorLimit)) {
                return true;
            } else {
                return false;
            }
        }
        return false;
    }

    protected abstract boolean isParentBodyNodeIsSuitableForNextBodyNode(Body parentCandidate);


    protected void extendMatrix(ScientificNumber matrixExtensionLimit) {

        this.factorLimit = matrixExtensionLimit;

        if (prevMatrixNode != null) {

            ScientificNumber extensionLimit = matrixExtensionLimit.divide(getSmallestExtendableBodyNode().getFactor());
            ScientificNumber currentLimit = prevMatrixNode.limitBody.getFactor();
            //log.info(" extensionLimit {} currentLimit: {}", extensionLimit, currentLimit);

            if (extensionLimit.isBiggerThan(prevMatrixNode.limitBody.getFactor())) {
                //log.info("prevMatrixNode.limitBody.getFactor()) PRE {}", prevMatrixNode.limitBody.getFactor());
                prevMatrixNode.extendMatrix(extensionLimit);
            }

            generateBodies();
            //extensionLimit = matrixExtensionLimit.divide(smallestActiveBodyNode.getFactor());
            //generateBodies();
            //log.info("EextensionLimit: {}", extensionLimit);

        }  else {
            //log.info("Creating new BodyNodes until matrixExtensionLimit: {}, largestActiveBodyNode.getFactor(): {}", matrixExtensionLimit, largestActiveBodyNode.getFactor());
            while (largestActiveBodyNode.getFactor().isSmallerThan(matrixExtensionLimit)) {createNextBodyNode();}
            generateBodiesForFirstMatrixNode();
        }
        //log.debug("limitBody: {}, factorLimit: {}", limitBody, factorLimit);
    }

    private BodyNode getSmallestExtendableBodyNode() {
        BodyNode walker = smallestActiveBodyNode;
        while (!walker.isExtendable()) {
            walker = walker.getLargerBodyNode();
        }
        return walker;
    }
}
