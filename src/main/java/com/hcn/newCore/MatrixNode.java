package com.hcn.newCore;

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

    public BodyNode getBodyNode(int bodyNodeId) {
        if (bodyNodeId < smallestActiveBodyNode.getBodyNodeId()) {return null;}
        BodyNode walker = smallestActiveBodyNode;
        while (walker != null && walker.getBodyNodeId() < bodyNodeId) {walker = walker.getLargerBodyNode();}
        return walker;
    }

    protected abstract void provideNextBodyNode();
    protected abstract void createNextBodyNode();
    public void generateBodies() {


            TreeSet<Body> generatedBodies = new TreeSet<>();
            BodyNode bodyProvider = smallestActiveBodyNode;
            //log.info(" limitBody {}", limitBody);
            while (bodyProvider != nextBodyNode) {
                //log.info(" bodyProvider {}", bodyProvider);
                generatedBodies.addAll(bodyProvider.generateBodies(factorLimit));
                bodyProvider = bodyProvider.getLargerBodyNode();
            }

            //log.info("Generated {} bodies", generatedBodies);
            //log.info("getLargestBody {}", limitBody);

            ScientificNumber oldFactorLimit = limitBody.getFactor();
            for (Body generatedBody : generatedBodies) {
                if (generatedBody.getFactor().isBiggerThan(oldFactorLimit)) {
                    oldFactorLimit = generatedBody.getFactor();
                    limitBody.setLargerBody(generatedBody);
                    generatedBody.setSmallerBody(limitBody);
                    generatedBody.setOffspringState(OffspringState.SUPERIOR_OFFSPRING);
                    generatedBody.getParent().getActtiveOffsprings().add(generatedBody);
                    generatedBody.getBodyNode().increaseActiveOffspringCounter();
                    //log.debug("counter for {} - {}", generatedBody.getBodyNode(), generatedBody.getBodyNode().getActiveOffspringCounter());
                    limitBody = generatedBody;
                } else {
                    generatedBody.setOffspringState(OffspringState.DEADEND_OFFSPRING);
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
        //log.debug("  nextBodyNodeActivationCheck, factorLimit: {}", factorLimit);
        if (nextBodyNode.getLastCreatedBody() == null) {
            //log.debug("   nextBodyNodeActivationCheck, lastProvider is null");
            Body parentCandidate = prevMatrixNode.smallestActiveBody;
            while (parentCandidate != null &&!isParentBodyNodeIsSuitableForNextBodyNode(parentCandidate)) {
                nextBodyNode.createBody(parentCandidate);
                nextBodyNode.getLastCreatedBody().setOffspringState(OffspringState.DEADEND_OFFSPRING);
                parentCandidate = parentCandidate.getLargerBody();
            }

            if (parentCandidate != null) {
                nextBodyNode.createBody(parentCandidate);
                nextBodyNode.getLastCreatedBody().setOffspringState(OffspringState.NEXT_BODYNODE_ENTRY);
            }
        }

        if (nextBodyNode.getLastCreatedBody().getOffspringState().equals(OffspringState.NEXT_BODYNODE_ENTRY)) {
            if (nextBodyNode.getLastCreatedBody().getFactor().isNotBiggerThan(factorLimit)) {
                //Correction, so bodyGeneration will start with this body, instead .largerBody of this
                Body entryBody = nextBodyNode.getLastCreatedBody();
                entryBody.getParent().getOffsprings().remove(entryBody);
                nextBodyNode.setLastCreatedBody(entryBody.getParent().getSmallerBody().getOffspringByBodyNode(nextBodyNode));
                log.debug("nextBodyNode.last: {}", nextBodyNode.getLastCreatedBody());
                return true;
            } else {
                log.debug("  nextBodyNodeActivationCheck CANNOT join, factor: {} larger than factorLimit: {}", nextBodyNode.getLastCreatedBody().getFactor(), factorLimit);
            }
        } else {
            log.debug("  nextBodyNodeActivationCheck DEADEND, cannot proceed");
        }

        return false;
        /*
        if (nextBodyNode.getLastParentProvider() != null) {
            ScientificNumber smallestFactor = nextBodyNode.getLastParentProvider().getFactor().multiply(nextBodyNode.getFactor());
            if (smallestFactor.isNotBiggerThan(factorLimit)) {
                //log.debug("  YES smallestFactor: {}, factorLimit: {}", smallestFactor, factorLimit);
            } else {
                //log.debug("  NO smallestFactor: {}, factorLimit: {}", smallestFactor, factorLimit);
            }
        } else {
            //log.debug("   nextBodyNodeActivationCheck, lastProvider is NULL");
        }


         */

    }

    protected abstract boolean isParentBodyNodeIsSuitableForNextBodyNode(Body parentCandidate);


    protected void extendMatrix(ScientificNumber matrixExtensionLimit) {

        this.factorLimit = matrixExtensionLimit;

        if (prevMatrixNode != null) {

            ScientificNumber extensionLimit = matrixExtensionLimit.divide(smallestActiveBodyNode.getFactor());
            ScientificNumber currentLimit = prevMatrixNode.limitBody.getFactor();
            //log.info(" extensionLimit {} currentLimit: {}", extensionLimit, currentLimit);

            if (extensionLimit.isBiggerThan(prevMatrixNode.limitBody.getFactor())) {
                //log.info("prevMatrixNode.limitBody.getFactor()) PRE {}", prevMatrixNode.limitBody.getFactor());
                prevMatrixNode.extendMatrix(extensionLimit);
            }

            if (isNextBodyNodeReadyToJoin()) {
                createNextBodyNode();
                log.debug("  nextBodyNodeActivationCheck SHOUL join, factor: {} larger than factorLimit: {}", largestActiveBodyNode.getLastCreatedBody().getFactor(), factorLimit);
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
}
