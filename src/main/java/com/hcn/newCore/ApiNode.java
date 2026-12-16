package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;


@Getter @Setter @SuperBuilder @Slf4j
public class ApiNode extends MatrixNode {

    private static ApiNode lastApiNode;

    public static ApiNode getLastApiNode() {return lastApiNode;}

    public static void initialize() {
        lastApiNode = ApiNode.builder().prevMatrixNode(null).valueLimit(new ScientificNumber(2, 0)).build();
        lastApiNode.firstPrime = Prime.getFirstPrime();
        lastApiNode.smallestActiveBodyNode = BodyNode.builder().parentNode(lastApiNode).bodyNodeId(1).smallerBodyNode(null).value(new ScientificNumber(2,0)).factor(new ScientificNumber(2, 0)).build();
        lastApiNode.nextBodyNode = BodyNode.builder().parentNode(lastApiNode).bodyNodeId(2).smallerBodyNode(lastApiNode.smallestActiveBodyNode).largerBodyNode(null).value(new ScientificNumber(4,0)).factor(new ScientificNumber(3, 0)).build();
        lastApiNode.smallestActiveBodyNode.setLargerBodyNode(lastApiNode.nextBodyNode);
        lastApiNode.largestActiveBodyNode = lastApiNode.smallestActiveBodyNode ;
        lastApiNode.limitBody = Body.builder().bodyNode(lastApiNode.smallestActiveBodyNode ).parent(null).value(new ScientificNumber(2, 0)).factor(new ScientificNumber(2, 0)).build();
        lastApiNode.smallestActiveBody = lastApiNode.limitBody;
        lastApiNode.smallestActiveBodyNode.setSmallestActiveBody(lastApiNode.limitBody);
        lastApiNode.smallestActiveBodyNode.setLargestActiveBody(lastApiNode.limitBody);
    }

    @Override
    protected void provideNextBodyNode() {
        nextBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(largestActiveBodyNode.getBodyNodeId() + 1)
                .value(largestActiveBodyNode.getValue().multiply(firstPrime.getValue()))
                .factor(new ScientificNumber(largestActiveBodyNode.getBodyNodeId() + 2, 0)).build();
        largestActiveBodyNode.setLargerBodyNode(nextBodyNode);
        nextBodyNode.setSmallerBodyNode(largestActiveBodyNode);
    }

    @Override
    public String toString() {
        return "ApiNode{" +
                "index=" + firstPrime.getIndex() +
                ", prime=" + firstPrime.getIntValue() +
                '}';
    }

    @Override
    public void createNextBodyNode() {
        largestActiveBodyNode = nextBodyNode;
        if (prevMatrixNode != null) {
            //createJoiningParentBody();
        }
        provideNextBodyNode();
        //log.debug(" createNextBodyNode bodyNode {} activated", largestActiveBodyNode);
    }

    @Override
    public String GUItabName() {
        return "A " + firstPrime.getIndex();
    }

    @Override
    protected boolean isParentBodyNodeIsSuitableForNextBodyNode(BodyNode parentCandidate) {
        return parentCandidate.getBodyNodeId() >= nextBodyNode.getBodyNodeId();
    }

    public void create() {
        prevMatrixNode = lastApiNode;
        nextMatrixNode = lastApiNode.nextMatrixNode;
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        firstPrime = transitionNode.firstPrime;
        prevMatrixNode.setNextMatrixNode(this);
        nextMatrixNode.setPrevMatrixNode(this);
        lastApiNode = this;
        limitBody = null;

        if (nextMatrixNode.getSmallestActiveBodyNode().getBodyNodeId() == firstPrime.getIndex()) {
            //log.info("ApiNode with index {} created", firstPrime.getIndex());

            if (transitionNode.getSmallestActiveBodyNode().equals(transitionNode.getLargestActiveBodyNode())) {
                createApiNodeWithForcedNextBodyNodeForTransition();
            } else {
                createApiNodeWithoutNextBodyNode();
            }
        }

/*
        if (transitionNode.getLimitBody().getBodyNode().equals(smallestActiveBodyNode)) {
            transitionNode.limitBody = nextMatrixNode.getSmallestActiveBodyNode().getLargestActiveBody();
            log.debug("HERE?? {}", transitionNode.limitBody);
            log.debug("HERE?? limitBody {}", limitBody);
            log.debug("HERE?? smallest {}, largest {}", transitionNode.getSmallestActiveBodyNode().getSmallestActiveBody(), transitionNode.getSmallestActiveBodyNode().getLargestActiveBody());
            log.debug("HERE?? largestActiveBodyNode {}, getLargestActiveBody: {}", largestActiveBodyNode, largestActiveBodyNode.getLargestActiveBody());
            log.debug("HERE?? getSmallestActiveParentNodeConnection {}", largestActiveBodyNode.getSmallestActiveParentNodeConnection());
        }

 */
    }

    private void createApiNodeWithoutNextBodyNode() {
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        createLocalBodyNodesFromTransitionNode(transitionNode);
        createNextBodyNode();
        resetPncConnectionsWithoutNextBodyNode(transitionNode);
        valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestActiveBodyNode().getValue());
        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestActiveBodyNode();

        Body largerNodeActiveBody = largestActiveBodyNode.getSmallestActiveBody();
        Body smallerNodeActiveBody = smallestActiveBodyNode.getSmallestActiveBody();

        Body nextActiveBody = determineNextBody(smallerNodeActiveBody, largerNodeActiveBody);

        while (nextActiveBody != null) {

            if (nextActiveBody.equals(smallerNodeActiveBody)) {
                recreateActiveBody(smallerNodeActiveBody, transitionBodyNodeToReset.getSmallestActiveParentNodeConnection(), transitionBodyNodeToReset);
                limitBody = smallerNodeActiveBody;
                log.debug("  -1- {}", limitBody);
                smallerNodeActiveBody = smallerNodeActiveBody.getNextActiveBody();
            } else {
                largerNodeActiveBody.setBodyNode(largestActiveBodyNode);
                recreateActiveBody(largerNodeActiveBody, transitionBodyNodeToReset.getLargeestActiveParentNodeConnection(), transitionBodyNodeToReset);
                limitBody = largerNodeActiveBody;
                log.debug("  -2- {}", limitBody);
                largerNodeActiveBody = largerNodeActiveBody.getNextActiveBody();
            }
            nextActiveBody = determineNextBody(smallerNodeActiveBody, largerNodeActiveBody);
        }


        smallestActiveBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
            //Body newTransitionActiveBody = transitionBodyNodeToReset.getSmallestActiveParentNodeConnection().createBody(discardedOffspring);
            //transitionBodyNodeToReset.getDiscardedOffsprings().add(newTransitionActiveBody);
        });
        largestActiveBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setBodyNode(largestActiveBodyNode);
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
            //Body newTransitionActiveBody = transitionBodyNodeToReset.getLargeestActiveParentNodeConnection().createBody(discardedOffspring);
            //transitionBodyNodeToReset.getDiscardedOffsprings().add(newTransitionActiveBody);
        });


    }

    private void resetPncConnectionsWithoutNextBodyNode(TransitionNode transitionNode) {
        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestActiveBodyNode();
        ParentNodeConnection pncTomMoveToLargerBodyNode = transitionBodyNodeToReset.getFirstPnc();
        pncTomMoveToLargerBodyNode.setLocalNode(largestActiveBodyNode);
        largestActiveBodyNode.setFirstPnc(pncTomMoveToLargerBodyNode);
        largestActiveBodyNode.setSmallestActiveParentNodeConnection(pncTomMoveToLargerBodyNode);
        largestActiveBodyNode.setLargeestActiveParentNodeConnection(pncTomMoveToLargerBodyNode);
        largestActiveBodyNode.setSmallestActiveBody(transitionBodyNodeToReset.getSmallestActiveBody());
        largestActiveBodyNode.setLargestActiveBody(transitionBodyNodeToReset.getLargestActiveBody());
        largestActiveBodyNode.getDiscardedOffsprings().addAll(transitionBodyNodeToReset.getDiscardedOffsprings());
        transitionBodyNodeToReset.getDiscardedOffsprings().clear();

        ParentNodeConnection smallerTransitionPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(null).parentBodyProvider(smallestActiveBodyNode).limitBody(null).hasActiveOffspring(smallestActiveBodyNode.getLargestActiveBody() == null ? false : true).nextPnc(null).build();
        ParentNodeConnection largerTransitionPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(smallerTransitionPnc).parentBodyProvider(largestActiveBodyNode).limitBody(null).hasActiveOffspring(largestActiveBodyNode.getLargestActiveBody() == null ? false : true).nextPnc(null).build();
        smallerTransitionPnc.setNextPnc(largerTransitionPnc);

        smallestActiveBodyNode.getOffSpringPncs().add(smallerTransitionPnc);
        largestActiveBodyNode.getOffSpringPncs().add(largerTransitionPnc);

        transitionBodyNodeToReset.setFirstPnc(smallerTransitionPnc);
        transitionBodyNodeToReset.setSmallestActiveParentNodeConnection(smallerTransitionPnc);

        if (largestActiveBodyNode.getLargestActiveBody() == null) {
            transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(smallerTransitionPnc);
        } else {
            transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(largerTransitionPnc);
        }

        if (transitionBodyNodeToReset.getNextActiveParentNodeConnection() != null) {
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionBodyNodeToReset.getNextActiveParentNodeConnection());
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().setJoiningParentBody(null);
            transitionBodyNodeToReset.setNextActiveParentNodeConnection(null);
        }
    }

    private static Body determineNextBody(Body newTransitionActiveBody, Body existingTransitionActiveBody) {
        if (existingTransitionActiveBody == null) {if (newTransitionActiveBody == null) {return null;}return newTransitionActiveBody;}
        if (newTransitionActiveBody == null) {return existingTransitionActiveBody;}
        return newTransitionActiveBody.getValue().isSmallerThan(existingTransitionActiveBody.getValue()) ? newTransitionActiveBody : existingTransitionActiveBody;
    }

    private void createApiNodeWithForcedNextBodyNodeForTransition() {
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        transitionNode.createNextBodyNode();
        createLocalBodyNodesFromTransitionNode(transitionNode);
        ParentNodeConnection smallPnc = createPncForForcedNextBodyNode(transitionNode);
        valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestActiveBodyNode().getValue());
        recreateActiveBodiesForTransitionNode(smallPnc, transitionNode);
    }

    private void recreateActiveBodiesForTransitionNode(ParentNodeConnection smallPnc, TransitionNode transitionNode) {
        Body transitionActiveBody = smallestActiveBodyNode.getSmallestActiveBody();
        while (transitionActiveBody != null) {
            recreateActiveBodyForTransition(transitionActiveBody, smallPnc, transitionNode.getSmallestActiveBodyNode());
            limitBody = transitionActiveBody;
            transitionActiveBody = transitionActiveBody.getNextActiveBody();
        }
    }

    private ParentNodeConnection createPncForForcedNextBodyNode(TransitionNode transitionNode) {
        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestActiveBodyNode();
        ParentNodeConnection smallPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(null).parentBodyProvider(smallestActiveBodyNode).limitBody(null).hasActiveOffspring(true).build();
        transitionBodyNodeToReset.setFirstPnc(smallPnc);
        transitionBodyNodeToReset.setSmallestActiveParentNodeConnection(smallPnc);
        smallestActiveBodyNode.getOffSpringPncs().add(smallPnc);
        transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(smallPnc);
        if (transitionBodyNodeToReset.getNextActiveParentNodeConnection() != null) {
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionBodyNodeToReset.getNextActiveParentNodeConnection());
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().setJoiningParentBody(null);
            transitionBodyNodeToReset.setNextActiveParentNodeConnection(null);
        }
        return smallPnc;
    }

    private void createLocalBodyNodesFromTransitionNode(TransitionNode transitionNode) {
        smallestActiveBodyNode = transitionNode.getSmallestActiveBodyNode();
        smallestActiveBodyNode.setSmallerBodyNode(null);
        transitionNode.setSmallestActiveBodyNode(smallestActiveBodyNode.getLargerBodyNode());
        transitionNode.getSmallestActiveBodyNode().setSmallerBodyNode(null);
        smallestActiveBodyNode.setLargerBodyNode(null);
        transitionNode.updateBodyNodeValueAndFactorWithoutFirstPrime();
        transitionNode.setFirstPrime(transitionNode.getFirstPrime().getNextPrime());
        smallestActiveBodyNode.setParentNode(this);
        smallestActiveBodyNode.setBodyNodeId(transitionNode.getTransitionTo());
        smallestActiveBodyNode.setValue(new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionNode.getTransitionTo()), 0));
        smallestActiveBodyNode.setFactor(new ScientificNumber(transitionNode.getTransitionTo() + 1, 0));
        largestActiveBodyNode = smallestActiveBodyNode;
        provideNextBodyNode();
    }

    private void recreateActiveBodyForTransition(Body transitionActiveBody, ParentNodeConnection creatorPnc, BodyNode transitionBodyNode) {
        transitionActiveBody.setValue(transitionActiveBody.getParent().getValue().multiply(creatorPnc.getParentBodyProvider().getValue()));
        transitionActiveBody.setFactor(transitionActiveBody.getParent().getFactor().multiply(creatorPnc.getParentBodyProvider().getFactor()));
        //log.debug("transitionActiveBody: {}", transitionActiveBody);

        Body newTransitionActiveBody = creatorPnc.createBody(transitionActiveBody);
        //log.debug("newTransitionActiveBody: {}", newTransitionActiveBody);
        if (transitionBodyNode.getSmallestActiveBody() == null) {
            //log.debug("1");
            transitionBodyNode.setSmallestActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        } else {
            //log.debug("2");
            transitionBodyNode.getLargestActiveBody().setNextActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        }
    }

    private void recreateActiveBody(Body parentActiveBody, ParentNodeConnection transitionPnc, BodyNode transitionBodyNode) {
        parentActiveBody.setValue(parentActiveBody.getParent().getValue().multiply(parentActiveBody.getParentNodeConnection().getLocalNode().getValue()));
        parentActiveBody.setFactor(parentActiveBody.getParent().getFactor().multiply(parentActiveBody.getParentNodeConnection().getLocalNode().getFactor()));

        Body newTransitionActiveBody = transitionPnc.createBody(parentActiveBody);

        if (transitionBodyNode.getSmallestActiveBody() == null) {
            //log.debug("1");
            transitionBodyNode.setSmallestActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        } else {
            //log.debug("2");
            transitionBodyNode.getLargestActiveBody().setNextActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        }
    }
}
