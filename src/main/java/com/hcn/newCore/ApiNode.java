package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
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
        provideNextBodyNode();
    }

    @Override
    public String GUItabName() {
        return "A " + firstPrime.getIndex();
    }

    @Override
    protected boolean isParentBodyNodeIsSuitableForNextBodyNode(BodyNode parentCandidate) {
        return parentCandidate.getBodyNodeId() >= nextBodyNode.getBodyNodeId();
    }

    private final TreeMap<ScientificNumber, Body> higherApiNodeActiveBodies = new TreeMap<>();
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
                createApiNodeWithForcedNextBodyNodeForTransition();
            } else {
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
            largerNodeActiveBody.setBodyNode(largestExtendableBodyNode);
            Body newTransitionActiveBody = transitionBodyNodeToReset.getLargestActiveParentNodeConnection().createBody(largerNodeActiveBody);
            higherApiNodeActiveBodies.put(largerNodeActiveBody.getValue(), largerNodeActiveBody);
            mergedFirstTransitionActiveBodies.add(newTransitionActiveBody);
        });

        BodyNode extendableBodyNodeWithLargerConnection = transitionBodyNodeToReset.getLargerBodyNode();
        while (extendableBodyNodeWithLargerConnection != transitionNode.nextBodyNode) {
            List<Body> activeBodies = extendableBodyNodeWithLargerConnection.getActiveBodies();
            activeBodies.forEach(activeBody -> {
                /*
                Body oldParent = activeBody.getParent();
                ScientificNumber higherApiNodeBodyValue = largestExtendableBodyNode.getValue().multiply(oldParent.getValue());
                Body largerNodeActiveBody = higherApiNodeActiveBodies.get(higherApiNodeBodyValue);
                log.debug("largerNodeActiveBody {} higherApiNodeBodyValue: {}", largerNodeActiveBody, higherApiNodeBodyValue);

                 */
            });

            List<Body> updatedDiscardedBodies = new ArrayList<>();

            for (Body oldDiscardedBody : extendableBodyNodeWithLargerConnection.getDiscardedOffsprings()) {
                Body oldParent = oldDiscardedBody.getParent();
                ScientificNumber higherApiNodeBodyValue = largestExtendableBodyNode.getValue().multiply(oldParent.getValue());
                Body largerNodeActiveBody = higherApiNodeActiveBodies.get(higherApiNodeBodyValue);
                if (largerNodeActiveBody != null) {
                    Body updatedDiscardedBody = extendableBodyNodeWithLargerConnection.getSmallestActiveParentNodeConnection().createBody(largerNodeActiveBody);
                    updatedDiscardedBodies.add(updatedDiscardedBody);
                }
            }
            extendableBodyNodeWithLargerConnection.getDiscardedOffsprings().clear();
            extendableBodyNodeWithLargerConnection.getDiscardedOffsprings().addAll(updatedDiscardedBodies);
            extendableBodyNodeWithLargerConnection = extendableBodyNodeWithLargerConnection.getLargerBodyNode();
        }

        smallestExtendableBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
        });
        largestExtendableBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setBodyNode(largestExtendableBodyNode);
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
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
        transitionBodyNodeToReset.setLargestActiveBody(mergedFirstTransitionActiveBodies.last());
        Body previousActiveBody = mergedFirstTransitionActiveBodies.first();
        mergedFirstTransitionActiveBodies.remove(mergedFirstTransitionActiveBodies.first());
        for (Body activeBody : mergedFirstTransitionActiveBodies) {
            previousActiveBody.setNextActiveBody(activeBody);
            previousActiveBody = activeBody;
        }
    }

    private void resetPncConnectionsWithoutNextBodyNode(TransitionNode transitionNode) {
        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestExtendableBodyNode();
        ParentNodeConnection pncTomMoveToLargerBodyNode = transitionBodyNodeToReset.getFirstPnc();
        pncTomMoveToLargerBodyNode.setLocalNode(largestExtendableBodyNode);
        largestExtendableBodyNode.setFirstPnc(pncTomMoveToLargerBodyNode);
        largestExtendableBodyNode.setSmallestActiveParentNodeConnection(pncTomMoveToLargerBodyNode);
        largestExtendableBodyNode.setLargestActiveParentNodeConnection(pncTomMoveToLargerBodyNode);
        largestExtendableBodyNode.setSmallestActiveBody(transitionBodyNodeToReset.getSmallestActiveBody());
        largestExtendableBodyNode.setLargestActiveBody(transitionBodyNodeToReset.getLargestActiveBody());
        largestExtendableBodyNode.getDiscardedOffsprings().addAll(transitionBodyNodeToReset.getDiscardedOffsprings());
        transitionBodyNodeToReset.getDiscardedOffsprings().clear();

        ParentNodeConnection smallerTransitionPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(null).parentBodyProvider(smallestExtendableBodyNode).limitBody(null).hasActiveOffspring(smallestExtendableBodyNode.getLargestActiveBody() == null ? false : true).nextPnc(null).build();

        smallestExtendableBodyNode.getOffSpringPncs().add(smallerTransitionPnc);
        transitionBodyNodeToReset.setFirstPnc(smallerTransitionPnc);
        transitionBodyNodeToReset.setSmallestActiveParentNodeConnection(smallerTransitionPnc);

        if (transitionBodyNodeToReset.getLargestActiveBody() == null) {
            transitionBodyNodeToReset.setLargestActiveParentNodeConnection(smallerTransitionPnc);
        } else {
            ParentNodeConnection largerTransitionPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(smallerTransitionPnc).parentBodyProvider(largestExtendableBodyNode).limitBody(null).hasActiveOffspring(largestExtendableBodyNode.getLargestActiveBody() == null ? false : true).nextPnc(null).build();
            smallerTransitionPnc.setNextPnc(largerTransitionPnc);
            largestExtendableBodyNode.getOffSpringPncs().add(largerTransitionPnc);
            transitionBodyNodeToReset.setLargestActiveParentNodeConnection(largerTransitionPnc);
        }

        BodyNode extendableBodyNodeWithLargerConnection = transitionBodyNodeToReset.getLargerBodyNode();
        while (extendableBodyNodeWithLargerConnection != transitionNode.nextBodyNode) {
            ParentNodeConnection pncToResetParent = extendableBodyNodeWithLargerConnection.getSmallestActiveParentNodeConnection();
            while (pncToResetParent != null) {
                pncToResetParent.getParentBodyProvider().getOffSpringPncs().remove(pncToResetParent);
                pncToResetParent.setParentBodyProvider(largestExtendableBodyNode);
                largestExtendableBodyNode.getOffSpringPncs().add(pncToResetParent);
                pncToResetParent = pncToResetParent.getNextPnc();
            }
            if (extendableBodyNodeWithLargerConnection.getNextActiveParentNodeConnection() != null) {
                extendableBodyNodeWithLargerConnection.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(extendableBodyNodeWithLargerConnection.getNextActiveParentNodeConnection());
                extendableBodyNodeWithLargerConnection.setNextActiveParentNodeConnection(null);
            }
            extendableBodyNodeWithLargerConnection.setNextActiveParentNodeConnection(null);
            extendableBodyNodeWithLargerConnection = extendableBodyNodeWithLargerConnection.getLargerBodyNode();
        }

        if (transitionNode.getNextBodyNode().getNextActiveParentNodeConnection() != null) {
            transitionNode.getNextBodyNode().getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionNode.getNextBodyNode().getNextActiveParentNodeConnection());
            transitionNode.getNextBodyNode().setNextActiveParentNodeConnection(null);
        }

        if (transitionBodyNodeToReset.getNextActiveParentNodeConnection() != null) {
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionBodyNodeToReset.getNextActiveParentNodeConnection());
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().setJoiningParentBody(null);
            transitionBodyNodeToReset.setNextActiveParentNodeConnection(null);
        }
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
        transitionBodyNodeToReset.setLargestActiveParentNodeConnection(smallPnc);
        if (transitionBodyNodeToReset.getNextActiveParentNodeConnection() != null) {
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionBodyNodeToReset.getNextActiveParentNodeConnection());
            transitionBodyNodeToReset.getNextActiveParentNodeConnection().setJoiningParentBody(null);
            transitionBodyNodeToReset.setNextActiveParentNodeConnection(null);
        }
        return smallPnc;
    }

    private void createLocalBodyNodesFromTransitionNode(TransitionNode transitionNode) {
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

        Body newTransitionActiveBody = creatorPnc.createBody(transitionActiveBody);
        if (transitionBodyNode.getSmallestActiveBody() == null) {
            transitionBodyNode.setSmallestActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        } else {
            transitionBodyNode.getLargestActiveBody().setNextActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        }
    }
}
