package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.TreeSet;


@Getter @Setter @SuperBuilder @Slf4j
public class ApiNode extends MatrixNode {

    private static ApiNode lastApiNode;

    public static ApiNode getLastApiNode() {return lastApiNode;}

    public static void initialize() {
        lastApiNode = ApiNode.builder().prevMatrixNode(null).valueLimit(new ScientificNumber(2, 0)).build();
        lastApiNode.firstPrime = Prime.getFirstPrime();
        lastApiNode.smallestProviderBodyNode = BodyNode.builder().parentNode(lastApiNode).bodyNodeId(1).smallerBodyNode(null).value(new ScientificNumber(2,0)).factor(new ScientificNumber(2, 0)).build();
        lastApiNode.nextBodyNode = BodyNode.builder().parentNode(lastApiNode).bodyNodeId(2).smallerBodyNode(lastApiNode.smallestProviderBodyNode).largerBodyNode(null).value(new ScientificNumber(4,0)).factor(new ScientificNumber(3, 0)).build();
        lastApiNode.smallestProviderBodyNode.setLargerBodyNode(lastApiNode.nextBodyNode);
        lastApiNode.largestExtendableBodyNode = lastApiNode.smallestProviderBodyNode;
        lastApiNode.limitBody = Body.builder().bodyNode(lastApiNode.smallestProviderBodyNode).parent(null).value(new ScientificNumber(2, 0)).factor(new ScientificNumber(2, 0)).build();
        lastApiNode.smallestProviderBodyNode.setSmallestActiveBody(lastApiNode.limitBody);
        lastApiNode.smallestProviderBodyNode.setLargestActiveBody(lastApiNode.limitBody);
        lastApiNode.setSmallestExtendableBodyNode(null);
        lastApiNode.setLargestExtendableBodyNode(null);
    }

    @Override
    protected void provideNextBodyNode() {
        nextBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(largestExtendableBodyNode.getBodyNodeId() + 1)
                .value(largestExtendableBodyNode.getValue().multiply(firstPrime.getValue()))
                .factor(new ScientificNumber(largestExtendableBodyNode.getBodyNodeId() + 2, 0)).build();
        largestExtendableBodyNode.setLargerBodyNode(nextBodyNode);
        nextBodyNode.setSmallerBodyNode(largestExtendableBodyNode);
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
        largestExtendableBodyNode = nextBodyNode;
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

    private final TreeSet<Body> higherApiNodeActiveBodies = new TreeSet<>();
    private final TreeSet<Body> mergedFirstTransitionActiveBodies = new TreeSet<>();

    public void create() {
        higherApiNodeActiveBodies.clear();
        mergedFirstTransitionActiveBodies.clear();

        prevMatrixNode = lastApiNode;
        nextMatrixNode = lastApiNode.nextMatrixNode;
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        firstPrime = transitionNode.firstPrime;
        prevMatrixNode.setNextMatrixNode(this);
        nextMatrixNode.setPrevMatrixNode(this);
        lastApiNode = this;
        limitBody = null;

        if (nextMatrixNode.getSmallestExtendableBodyNode().getBodyNodeId() == firstPrime.getIndex()) {
            if (transitionNode.getSmallestExtendableBodyNode().equals(transitionNode.getLargestExtendableBodyNode())) {
                //log.debug("ApiNode createApiNodeWithForcedNextBodyNodeForTransition");
                createApiNodeWithForcedNextBodyNodeForTransition();
            } else {
                //log.debug("ApiNode createApiNodeWithoutNextBodyNode");
                createApiNodeWithoutNextBodyNode();
            }
        }
    }

    private void createApiNodeWithoutNextBodyNode() {
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        createLocalBodyNodesFromTransitionNode(transitionNode);
        createNextBodyNode();
        resetPncConnectionsWithoutNextBodyNode(transitionNode);
        valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestExtendableBodyNode().getValue());
        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestExtendableBodyNode();

        /*
        List<Body> smallerNodeActiveBodies = smallestExtendableBodyNode.getActiveBodies();
        List<Body> largerNodeActiveBodies = largestExtendableBodyNode.getActiveBodies();

        smallerNodeActiveBodies.forEach(smallerNodeActiveBody -> {
            smallerNodeActiveBody.setValue(smallerNodeActiveBody.getParent().getValue().multiply(smallestExtendableBodyNode.getValue()));
            smallerNodeActiveBody.setFactor(smallerNodeActiveBody.getParent().getFactor().multiply(smallestExtendableBodyNode.getFactor()));
            Body newTransitionActiveBody = transitionBodyNodeToReset.getSmallestActiveParentNodeConnection().createBody(smallerNodeActiveBody);
            mergedFirstTransitionActiveBodies.add(newTransitionActiveBody);
        });

        largerNodeActiveBodies.forEach(largerNodeActiveBody -> {
            largerNodeActiveBody.setValue(largerNodeActiveBody.getParent().getValue().multiply(largestExtendableBodyNode.getValue()));
            largerNodeActiveBody.setFactor(largerNodeActiveBody.getParent().getFactor().multiply(largestExtendableBodyNode.getFactor()));
            Body newTransitionActiveBody = transitionBodyNodeToReset.getLargeestActiveParentNodeConnection().createBody(largerNodeActiveBody);
            higherApiNodeActiveBodies.add(largerNodeActiveBody);
            mergedFirstTransitionActiveBodies.add(newTransitionActiveBody);
        });

        if (largestExtendableBodyNode.getLargestActiveBody() == null) {
            limitBody = smallestExtendableBodyNode.getLargestActiveBody();
        } else {
            if (smallestExtendableBodyNode.getLargestActiveBody() == null) {
                limitBody = largestExtendableBodyNode.getLargestActiveBody();
            } else {
                if (smallestExtendableBodyNode.getLargestActiveBody().getValue().isBiggerThan(largestExtendableBodyNode.getLargestActiveBody().getValue())) {
                    limitBody = smallestExtendableBodyNode.getLargestActiveBody();
                } else {
                    limitBody = largestExtendableBodyNode.getLargestActiveBody();
                }
            }
        }
        transitionBodyNodeToReset.setSmallestActiveBody(mergedFirstTransitionActiveBodies.first());
        transitionBodyNodeToReset.setSmallestActiveBody(mergedFirstTransitionActiveBodies.last());
        Body previousActiveBody = mergedFirstTransitionActiveBodies.first();
        mergedFirstTransitionActiveBodies.remove(mergedFirstTransitionActiveBodies.first());
        for (Body activeBody : mergedFirstTransitionActiveBodies) {
            previousActiveBody.setNextActiveBody(activeBody);
            previousActiveBody = activeBody;
        }
         */

        Body largerNodeActiveBody = largestExtendableBodyNode.getSmallestActiveBody();
        Body smallerNodeActiveBody = smallestExtendableBodyNode.getSmallestActiveBody();

        Body nextActiveBody = determineNextBody(smallerNodeActiveBody, largerNodeActiveBody);

        //log.debug("smallerNodeActiveBody: {}, largerNodeActiveBody: {}  - nextActiveBody: {}", smallerNodeActiveBody, largerNodeActiveBody, nextActiveBody);
        while (nextActiveBody != null) {

            if (nextActiveBody.equals(smallerNodeActiveBody)) {
                recreateActiveBody(smallerNodeActiveBody, transitionBodyNodeToReset.getSmallestActiveParentNodeConnection(), transitionBodyNodeToReset);
                limitBody = smallerNodeActiveBody;
                //log.debug("  -1- {}", limitBody);
                smallerNodeActiveBody = smallerNodeActiveBody.getNextActiveBody();
            } else {
                largerNodeActiveBody.setBodyNode(largestExtendableBodyNode);
                recreateActiveBody(largerNodeActiveBody, transitionBodyNodeToReset.getLargeestActiveParentNodeConnection(), transitionBodyNodeToReset);
                limitBody = largerNodeActiveBody;
                //log.debug("  -2- {}", limitBody);
                largerNodeActiveBody = largerNodeActiveBody.getNextActiveBody();
            }
            nextActiveBody = determineNextBody(smallerNodeActiveBody, largerNodeActiveBody);
        }




        smallestExtendableBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
            //Body newTransitionActiveBody = transitionBodyNodeToReset.getSmallestActiveParentNodeConnection().createBody(discardedOffspring);
            //transitionBodyNodeToReset.getDiscardedOffsprings().add(newTransitionActiveBody);
        });
        largestExtendableBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setBodyNode(largestExtendableBodyNode);
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
            //Body newTransitionActiveBody = transitionBodyNodeToReset.getLargeestActiveParentNodeConnection().createBody(discardedOffspring);
            //transitionBodyNodeToReset.getDiscardedOffsprings().add(newTransitionActiveBody);
        });

        /*
        BodyNode extendableBodyNodeWithLargerConnection = transitionBodyNodeToReset.getLargerBodyNode();
        while (extendableBodyNodeWithLargerConnection != transitionNode.nextBodyNode) {
            List<Body> activeBodies = extendableBodyNodeWithLargerConnection.getActiveBodies();
            activeBodies.forEach(activeBody -> {

            });
            extendableBodyNodeWithLargerConnection = extendableBodyNodeWithLargerConnection.getLargerBodyNode();
        }

         */

        //log.debug("smallestProviderBodyNode {}", transitionNode.smallestProviderBodyNode);
        //log.debug("smallestExtendableBodyNode {}", transitionNode.smallestExtendableBodyNode);
        //log.debug("largestExtendableBodyNode {}", transitionNode.largestExtendableBodyNode);
        //log.debug("nextBodyNode {}", transitionNode.nextBodyNode);
    }

    private void resetPncConnectionsWithoutNextBodyNode(TransitionNode transitionNode) {
        //log.debug("ApiNode createLocalBodyNodesFromTransitionNode");

        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestExtendableBodyNode();
        ParentNodeConnection pncTomMoveToLargerBodyNode = transitionBodyNodeToReset.getFirstPnc();
        pncTomMoveToLargerBodyNode.setLocalNode(largestExtendableBodyNode);
        largestExtendableBodyNode.setFirstPnc(pncTomMoveToLargerBodyNode);
        largestExtendableBodyNode.setSmallestActiveParentNodeConnection(pncTomMoveToLargerBodyNode);
        largestExtendableBodyNode.setLargeestActiveParentNodeConnection(pncTomMoveToLargerBodyNode);
        largestExtendableBodyNode.setSmallestActiveBody(transitionBodyNodeToReset.getSmallestActiveBody());
        largestExtendableBodyNode.setLargestActiveBody(transitionBodyNodeToReset.getLargestActiveBody());
        largestExtendableBodyNode.getDiscardedOffsprings().addAll(transitionBodyNodeToReset.getDiscardedOffsprings());
        transitionBodyNodeToReset.getDiscardedOffsprings().clear();

        ParentNodeConnection smallerTransitionPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(null).parentBodyProvider(smallestExtendableBodyNode).limitBody(null).hasActiveOffspring(smallestExtendableBodyNode.getLargestActiveBody() == null ? false : true).nextPnc(null).build();

        smallestExtendableBodyNode.getOffSpringPncs().add(smallerTransitionPnc);
        transitionBodyNodeToReset.setFirstPnc(smallerTransitionPnc);
        transitionBodyNodeToReset.setSmallestActiveParentNodeConnection(smallerTransitionPnc);

        if (transitionBodyNodeToReset.getLargestActiveBody() == null) {
            //log.debug("ApiNode largestExtendableBodyNode.getLargestActiveBody() == null)");
            transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(smallerTransitionPnc);
        } else {
            //log.debug("ApiNode largestExtendableBodyNode.getLargestActiveBody() != null)");
            ParentNodeConnection largerTransitionPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(smallerTransitionPnc).parentBodyProvider(largestExtendableBodyNode).limitBody(null).hasActiveOffspring(largestExtendableBodyNode.getLargestActiveBody() == null ? false : true).nextPnc(null).build();
            smallerTransitionPnc.setNextPnc(largerTransitionPnc);
            largestExtendableBodyNode.getOffSpringPncs().add(largerTransitionPnc);
            transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(largerTransitionPnc);
        }

        BodyNode extendableBodyNodeWithLargerConnection = transitionBodyNodeToReset.getLargerBodyNode();
        while (extendableBodyNodeWithLargerConnection != transitionNode.nextBodyNode) {
            //log.debug("extendableBodyNodeWithLargerConnection: {}", extendableBodyNodeWithLargerConnection);
            ParentNodeConnection pncToResetParent = extendableBodyNodeWithLargerConnection.getSmallestActiveParentNodeConnection();

            while (pncToResetParent != null) {
                pncToResetParent.getParentBodyProvider().getOffSpringPncs().remove(pncToResetParent);
                pncToResetParent.setParentBodyProvider(largestExtendableBodyNode);
                largestExtendableBodyNode.getOffSpringPncs().add(pncToResetParent);
                pncToResetParent = pncToResetParent.getNextPnc();
            }
            extendableBodyNodeWithLargerConnection.setNextActiveParentNodeConnection(null);
            extendableBodyNodeWithLargerConnection = extendableBodyNodeWithLargerConnection.getLargerBodyNode();
        }

        transitionNode.getNextBodyNode().setNextActiveParentNodeConnection(null);

        //log.debug("transitionBodyNodeToReset.getNextActiveParentNodeConnection(): {}", transitionBodyNodeToReset.getNextActiveParentNodeConnection());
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
        valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestExtendableBodyNode().getValue());
        recreateActiveBodiesForTransitionNode(smallPnc, transitionNode);
    }

    private void recreateActiveBodiesForTransitionNode(ParentNodeConnection smallPnc, TransitionNode transitionNode) {
        Body transitionActiveBody = smallestExtendableBodyNode.getSmallestActiveBody();
        while (transitionActiveBody != null) {
            recreateActiveBodyForTransition(transitionActiveBody, smallPnc, transitionNode.getSmallestExtendableBodyNode());
            limitBody = transitionActiveBody;
            transitionActiveBody = transitionActiveBody.getNextActiveBody();
        }
    }

    private ParentNodeConnection createPncForForcedNextBodyNode(TransitionNode transitionNode) {
        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestExtendableBodyNode();
        ParentNodeConnection smallPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(null).parentBodyProvider(smallestExtendableBodyNode).limitBody(null).hasActiveOffspring(true).build();
        transitionBodyNodeToReset.setFirstPnc(smallPnc);
        transitionBodyNodeToReset.setSmallestActiveParentNodeConnection(smallPnc);
        smallestExtendableBodyNode.getOffSpringPncs().add(smallPnc);
        transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(smallPnc);
        if (transitionBodyNodeToReset.getNextActiveParentNodeConnection() != null) {
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionBodyNodeToReset.getNextActiveParentNodeConnection());
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().setJoiningParentBody(null);
            transitionBodyNodeToReset.setNextActiveParentNodeConnection(null);
        }
        return smallPnc;
    }

    private void createLocalBodyNodesFromTransitionNode(TransitionNode transitionNode) {
        //log.debug("ApiNode createLocalBodyNodesFromTransitionNode");
        smallestExtendableBodyNode = transitionNode.getSmallestExtendableBodyNode();
        smallestExtendableBodyNode.setSmallerBodyNode(null);
        transitionNode.setSmallestExtendableBodyNode(smallestExtendableBodyNode.getLargerBodyNode());
        transitionNode.setSmallestProviderBodyNode(transitionNode.getSmallestExtendableBodyNode());
        transitionNode.getSmallestExtendableBodyNode().setSmallerBodyNode(null);
        smallestExtendableBodyNode.setLargerBodyNode(null);
        transitionNode.updateBodyNodeValueAndFactorWithoutFirstPrime();
        transitionNode.setFirstPrime(transitionNode.getFirstPrime().getNextPrime());
        smallestExtendableBodyNode.setParentNode(this);
        smallestExtendableBodyNode.setBodyNodeId(transitionNode.getTransitionTo());
        smallestExtendableBodyNode.setValue(new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionNode.getTransitionTo()), 0));
        smallestExtendableBodyNode.setFactor(new ScientificNumber(transitionNode.getTransitionTo() + 1, 0));
        largestExtendableBodyNode = smallestExtendableBodyNode;
        smallestProviderBodyNode = smallestExtendableBodyNode;
        provideNextBodyNode();
    }

    private void recreateActiveBodyForTransition(Body transitionActiveBody, ParentNodeConnection creatorPnc, BodyNode transitionBodyNode) {
        transitionActiveBody.setValue(transitionActiveBody.getParent().getValue().multiply(creatorPnc.getParentBodyProvider().getValue()));
        transitionActiveBody.setFactor(transitionActiveBody.getParent().getFactor().multiply(creatorPnc.getParentBodyProvider().getFactor()));
        //log.debug("transitionActiveBody: {}", transitionActiveBody);

        Body newTransitionActiveBody = creatorPnc.createBody(transitionActiveBody);
        //log.debug(" newTransitionActiveBody: {}", newTransitionActiveBody);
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
        //log.debug(" newTransitionActiveBody: {}", newTransitionActiveBody);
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
