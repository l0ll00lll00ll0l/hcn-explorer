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
    public static void setLastApiNode(ApiNode apiNode) {lastApiNode = apiNode;}

    public static void initialize() {
        lastApiNode = ApiNode.builder().prevMatrixNode(null).valueLimit(new ScientificNumber(2, 0)).firstPrime(Prime.getFirstPrime()).build();
        lastApiNode.smallestProviderBodyNode = BodyNode.builder().parentNode(lastApiNode).bodyNodeId(1).value(new ScientificNumber(2,0)).factor(new ScientificNumber(2, 0)).build();
        lastApiNode.nextBodyNode = BodyNode.builder().parentNode(lastApiNode).bodyNodeId(2).smallerBodyNode(lastApiNode.smallestProviderBodyNode).value(new ScientificNumber(4,0)).factor(new ScientificNumber(3, 0)).build();
        lastApiNode.smallestProviderBodyNode.setLargerBodyNode(lastApiNode.nextBodyNode);
        lastApiNode.largestExtendableBodyNode = lastApiNode.smallestProviderBodyNode;
        lastApiNode.limitBody = Body.builder().bodyNode(lastApiNode.smallestProviderBodyNode).parent(null).value(new ScientificNumber(2, 0)).factor(new ScientificNumber(2, 0)).build();
        lastApiNode.smallestProviderBodyNode.setSmallestActiveBody(lastApiNode.limitBody);
        lastApiNode.smallestProviderBodyNode.setLargestActiveBody(lastApiNode.limitBody);
        lastApiNode.smallestProviderBodyNode.setFirstActiveBody(lastApiNode.limitBody);
        lastApiNode.setSmallestExtendableBodyNode(null);
        lastApiNode.setLargestExtendableBodyNode(null);

        lastTransition = ApiNode.builder().prevMatrixNode(lastApiNode).valueLimit(new ScientificNumber(6, 0)).firstPrime(Prime.getFirstPrime().getNextPrime()).nextMatrixNode(null).build();
        lastApiNode.setNextMatrixNode(lastTransition);

        lastTransition.smallestExtendableBodyNode = BodyNode.builder().parentNode(lastTransition).bodyNodeId(1).value(new ScientificNumber(3, 0)).factor(new ScientificNumber(2, 0)).build();
        lastTransition.largestExtendableBodyNode = lastTransition.smallestExtendableBodyNode;
        lastTransition.smallestProviderBodyNode = lastTransition.smallestExtendableBodyNode;
        lastTransition.nextBodyNode = BodyNode.builder().smallerBodyNode(lastTransition.smallestExtendableBodyNode).parentNode(lastTransition).bodyNodeId(2).value(new ScientificNumber(9, 0)).factor(new ScientificNumber(3, 0)).build();
        lastTransition.smallestExtendableBodyNode.setLargerBodyNode(lastTransition.nextBodyNode);
        lastTransition.limitBody = Body.builder().bodyNode(lastTransition.smallestExtendableBodyNode).parent(ApiNode.getLastApiNode().getLimitBody()).value(new ScientificNumber(6, 0)).factor(new ScientificNumber(4, 0)).build();
        lastTransition.smallestExtendableBodyNode.setFirstPnc(ParentNodeConnection.builder().localNode(lastTransition.smallestExtendableBodyNode).parentBodyProvider(ApiNode.getLastApiNode().smallestProviderBodyNode).limitBody(lastTransition.limitBody).prevPnc(null).hasActiveOffspring(true).build());
        lastTransition.smallestExtendableBodyNode.setSmallestActiveParentNodeConnection(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.smallestExtendableBodyNode.setLargestActiveParentNodeConnection(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.smallestExtendableBodyNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(lastTransition.smallestExtendableBodyNode).parentBodyProvider(ApiNode.getLastApiNode().nextBodyNode).limitBody(null).prevPnc(lastTransition.smallestExtendableBodyNode.getSmallestActiveParentNodeConnection()).build());
        lastApiNode.getSmallestProviderBodyNode().getOffSpringPncs().add(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.limitBody.setParentNodeConnection(lastTransition.smallestExtendableBodyNode.getFirstPnc());
        lastTransition.smallestExtendableBodyNode.setSmallestActiveBody(lastTransition.limitBody);
        lastTransition.smallestExtendableBodyNode.setLargestActiveBody(lastTransition.limitBody);
        lastTransition.smallestExtendableBodyNode.setFirstActiveBody(lastTransition.limitBody);
        lastApiNode.getLimitBody().getSuperiorOffSprings().add(lastTransition.limitBody);
        lastApiNode = (ApiNode) lastTransition;
    }

    public void initializeAsLastMatrixNode() {
        //log.info("{}", prevMatrixNode.getLargestExtendableBodyNode());

        smallestProviderBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(1).value(firstPrime.getValue()).factor(new ScientificNumber(2, 0)).build();
        smallestExtendableBodyNode = smallestProviderBodyNode;
        largestExtendableBodyNode = smallestExtendableBodyNode;
        provideNextBodyNode();
        smallestExtendableBodyNode.setFirstPnc(ParentNodeConnection.builder().localNode(smallestExtendableBodyNode).parentBodyProvider(prevMatrixNode.smallestProviderBodyNode).prevPnc(null).hasActiveOffspring(true).build());
        smallestExtendableBodyNode.setSmallestActiveParentNodeConnection(smallestExtendableBodyNode.getFirstPnc());
        //log.info("{}", prevMatrixNode.getLargestExtendableBodyNode());
        smallestExtendableBodyNode.getFirstPnc().setNextPnc(ParentNodeConnection.builder().localNode(smallestExtendableBodyNode).parentBodyProvider(prevMatrixNode.largestExtendableBodyNode).prevPnc(smallestExtendableBodyNode.getFirstPnc()).hasActiveOffspring(prevMatrixNode.largestExtendableBodyNode.getSmallestActiveBody() != null).build());
        if (smallestExtendableBodyNode.getFirstPnc().getNextPnc().isHasActiveOffspring()) {
            smallestExtendableBodyNode.setLargestActiveParentNodeConnection(smallestExtendableBodyNode.getFirstPnc().getNextPnc());
        } else {
            smallestExtendableBodyNode.setLargestActiveParentNodeConnection(smallestExtendableBodyNode.getFirstPnc());
        }

        prevMatrixNode.generatedBodies.forEach(activeBody -> {
            Body generatedBody;
            if (activeBody.getBodyNode().equals(prevMatrixNode.smallestProviderBodyNode)) {
                generatedBody = smallestExtendableBodyNode.getSmallestActiveParentNodeConnection().createBody(activeBody);
                generatedBodies.add(generatedBody);
            } else {
                generatedBody = smallestExtendableBodyNode.getLargestActiveParentNodeConnection().createBody(activeBody);
                generatedBodies.add(generatedBody);
            }
            activeBody.getSuperiorOffSprings().add(generatedBody);
        });

        smallestExtendableBodyNode.setFirstActiveBody(generatedBodies.first());
        smallestExtendableBodyNode.setSmallestActiveBody(generatedBodies.first());
        smallestExtendableBodyNode.setLargestActiveBody(generatedBodies.last());

        Body prevActive = null;

        for (Body activeBody : generatedBodies) {
            if (prevActive != null) {prevActive.setNextActiveBody(activeBody);}
            activeBody.setPrevActiveBody(prevActive);
            prevActive = activeBody;
        }

        limitBody = generatedBodies.last();
    }

    @Override
    protected void provideNextBodyNode() {
        nextBodyNode = BodyNode.builder().parentNode(this).bodyNodeId(largestExtendableBodyNode.getBodyNodeId() + 1)
                .value(largestExtendableBodyNode.getValue().multiply(firstPrime.getValue())).smallerBodyNode(largestExtendableBodyNode)
                .factor(new ScientificNumber(largestExtendableBodyNode.getBodyNodeId() + 2, 0)).build();
        largestExtendableBodyNode.setLargerBodyNode(nextBodyNode);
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

    private final TreeMap<ScientificNumber, Body> transitionFromActiveBodies = new TreeMap<>();
    private final TreeSet<Body> mergedFirstTransitionActiveBodies = new TreeSet<>();

    static int transitionCounter = 0;
    public void create() {
        transitionFromActiveBodies.clear();
        mergedFirstTransitionActiveBodies.clear();

        prevMatrixNode = lastApiNode;
        nextMatrixNode = lastApiNode.nextMatrixNode;
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        firstPrime = transitionNode.firstPrime;
        prevMatrixNode.setNextMatrixNode(this);
        nextMatrixNode.setPrevMatrixNode(this);
        lastApiNode = this;
        limitBody = null;

        //TODO activeBodeis for transitionFromBodyNode should be created from prevApis activeBody + transitionFromBodyNode until valluelimit

        log.debug("transitionCounter=" + transitionCounter);
        if (transitionCounter == 5) {
            new ApiNodeCreator(transitionNode, this);
        } else {
            if (nextMatrixNode.getSmallestExtendableBodyNode().getBodyNodeId() == firstPrime.getIndex()) {
                if (transitionNode.getSmallestExtendableBodyNode().equals(transitionNode.getLargestExtendableBodyNode())) {
                    createApiNodeWithForcedNextBodyNodeForTransition();
                } else {
                    createApiNodeWithoutNextBodyNode();
                }
            } else {
                createApiNodeWithoutImmediateTransitionBodyNode();
            }
        }

        transitionCounter++;
    }

    private void createApiNodeWithoutImmediateTransitionBodyNode() {
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        transitionNode.updateBodyNodeValueAndFactorWithoutFirstPrime();

        BodyNode deactivatedBodyNode = transitionNode.getSmallestProviderBodyNode();
        while (deactivatedBodyNode.getSmallerBodyNode() != null) {
            deactivatedBodyNode = deactivatedBodyNode.getSmallerBodyNode();
        }

        createApiBodyNodesFromDeactivatedBodyNode(transitionNode, deactivatedBodyNode);
        deactivatedBodyNode.getLargerBodyNode().setSmallerBodyNode(null);
        deactivatedBodyNode.setLargerBodyNode(null);

        resetPncConnectionsFromDeactivateTransitionBodyNode(deactivatedBodyNode);
        updateActiveBodiesOfDeactivatedTransitionNode(deactivatedBodyNode);
        addNewApiPnsToNonImmediateTransitionNodes(transitionNode, transitionNode.smallestExtendableBodyNode);
        valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestExtendableBodyNode().getValue());
        updateBodiesForNonImmediateTransitionBodyNodes(transitionNode.smallestExtendableBodyNode, transitionNode);
        updateActiveBodiesForTransitionFromBodyNode();
        limitBody = smallestExtendableBodyNode.getLargestActiveBody();
    }

    private void updateActiveBodiesOfDeactivatedTransitionNode(BodyNode deactivatedBodyNode) {

        List<Body> updatedTransitionToApiNodeActiveBodies = new ArrayList<>();
        for (Body body : deactivatedBodyNode.getActiveBodies()) {
            Body oldParent = body.getParent();
            Body updatedActiveBody;
            if (body.getParentNodeConnection().equals(smallestExtendableBodyNode.getSmallestActiveParentNodeConnection())) {
                updatedActiveBody = smallestExtendableBodyNode.getSmallestActiveParentNodeConnection().createBody(oldParent);
                transitionFromActiveBodies.put(updatedActiveBody.getValue(), updatedActiveBody);
            } else {
                updatedActiveBody = smallestProviderBodyNode.getSmallerBodyNode().getSmallestActiveParentNodeConnection().createBody(oldParent);
                updatedTransitionToApiNodeActiveBodies.add(updatedActiveBody);
            }
            oldParent.getSuperiorOffSprings().remove(body);
            oldParent.getSuperiorOffSprings().add(updatedActiveBody);

        }

        if (!updatedTransitionToApiNodeActiveBodies.isEmpty()) {
            linkActiveBodies(smallestProviderBodyNode.getSmallerBodyNode(), updatedTransitionToApiNodeActiveBodies);
        }

        for (Body discardedBody : deactivatedBodyNode.getDiscardedOffsprings()) {
            Body oldParent = discardedBody.getParent();
            oldParent.getDiscardedOffSprings().remove(discardedBody);
            if (discardedBody.getParentNodeConnection().equals(smallestExtendableBodyNode.getSmallestActiveParentNodeConnection())) {
                Body updatedDiscardedBody = smallestExtendableBodyNode.getSmallestActiveParentNodeConnection().createBody(oldParent);
                smallestExtendableBodyNode.getDiscardedOffsprings().add(updatedDiscardedBody);
                oldParent.getDiscardedOffSprings().add(updatedDiscardedBody);
                //log.debug("Ext offspring: " + discardedBody);
            } else {
                Body updatedDiscardedOffspring = smallestProviderBodyNode.getSmallerBodyNode().getSmallestActiveParentNodeConnection().createBody(oldParent);
                smallestProviderBodyNode.getSmallerBodyNode().getDiscardedOffsprings().add(updatedDiscardedOffspring);
                oldParent.getDiscardedOffSprings().add(updatedDiscardedOffspring);
                //log.debug("Deact offspring: " + discardedBody);
            }
        }
    }

    private void resetPncConnectionsFromDeactivateTransitionBodyNode(BodyNode deactivatedBodyNode) {

        largestExtendableBodyNode.setFirstPnc(deactivatedBodyNode.getSmallestActiveParentNodeConnection());
        largestExtendableBodyNode.getFirstPnc().setLocalNode(largestExtendableBodyNode);
        largestExtendableBodyNode.setSmallestActiveParentNodeConnection(largestExtendableBodyNode.getFirstPnc());
        largestExtendableBodyNode.setLargestActiveParentNodeConnection(largestExtendableBodyNode.getSmallestActiveParentNodeConnection());

        if (deactivatedBodyNode.getSmallestActiveParentNodeConnection().getPrevPnc() != null) {
            smallestProviderBodyNode.getSmallerBodyNode().setFirstPnc(deactivatedBodyNode.getSmallestActiveParentNodeConnection().getPrevPnc());
            smallestProviderBodyNode.getSmallerBodyNode().getFirstPnc().setLocalNode(smallestProviderBodyNode.getSmallerBodyNode());
            smallestProviderBodyNode.getSmallerBodyNode().setSmallestActiveParentNodeConnection(smallestProviderBodyNode.getSmallerBodyNode().getFirstPnc());
            smallestProviderBodyNode.getSmallerBodyNode().setLargestActiveParentNodeConnection(smallestProviderBodyNode.getSmallerBodyNode().getSmallestActiveParentNodeConnection());
        }
    }

    private void createApiBodyNodesFromDeactivatedBodyNode(TransitionNode transitionNode, BodyNode deactivatedBodyNode) {

        largestExtendableBodyNode = BodyNode.builder().bodyNodeId(transitionNode.getTransitionFrom()).parentNode(this)
                .value(new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionNode.getTransitionFrom()), 0))
                .factor(new ScientificNumber(transitionNode.getTransitionFrom() + (double) 1, 0)).build();
        smallestExtendableBodyNode = largestExtendableBodyNode;
        smallestProviderBodyNode = smallestExtendableBodyNode;

        if (deactivatedBodyNode.getSmallestActiveParentNodeConnection().getPrevPnc() != null) {
            smallestProviderBodyNode.setSmallerBodyNode(BodyNode.builder().bodyNodeId(transitionNode.getTransitionTo()).parentNode(this).largerBodyNode(smallestProviderBodyNode)
                    .value(new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionNode.getTransitionTo()), 0))
                    .factor(new ScientificNumber(transitionNode.getTransitionTo() + (double) 1, 0)).build());
        }
        provideNextBodyNode();
    }

    private void createApiNodeWithoutNextBodyNode() {
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        createLowerLocalBodyNodesFromTransitionNode(transitionNode);
        createNextBodyNode();
        resetPncConnectionsWithoutNextBodyNode(transitionNode);
        valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestExtendableBodyNode().getValue());
        BodyNode transitionBodyNodeToReset = transitionNode.getSmallestExtendableBodyNode();
        updateActiveBodiesOfImmediateTransitionBodyNode(transitionBodyNodeToReset);
        updateBodiesForNonImmediateTransitionBodyNodes(transitionBodyNodeToReset.getLargerBodyNode(), transitionNode);
        updateDiscardedBodiesForApiBodyNodes();
        determineLimitBodyForApi();
        updateActiveBodiesForTransitionFromBodyNode();
        updateActiveBodiesForImmediateTransitionBodyNode(transitionBodyNodeToReset);
    }

    private void updateActiveBodiesForTransitionFromBodyNode() {
        if (!transitionFromActiveBodies.isEmpty()) {
            linkActiveBodies(largestExtendableBodyNode, new ArrayList<>(transitionFromActiveBodies.values()));
        }
    }

    private void linkActiveBodies(BodyNode bodyNode, List<Body> activeBodies) {
        bodyNode.setSmallestActiveBody(activeBodies.get(0));
        bodyNode.setLargestActiveBody(activeBodies.get(activeBodies.size() - 1));
        Body prev = null;
        for (Body activeBody : activeBodies) {
            activeBody.setPrevActiveBody(prev);
            activeBody.setNextActiveBody(null);
            if (prev != null) {prev.setNextActiveBody(activeBody);}
            prev = activeBody;
        }
    }

    private void updateActiveBodiesForImmediateTransitionBodyNode(BodyNode transitionBodyNodeToReset) {
        linkActiveBodies(transitionBodyNodeToReset, new ArrayList<>(mergedFirstTransitionActiveBodies));
    }

    private void determineLimitBodyForApi() {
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
    }

    private void updateDiscardedBodiesForApiBodyNodes() {
        smallestExtendableBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
        });
        largestExtendableBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
            discardedOffspring.setBodyNode(largestExtendableBodyNode);
            discardedOffspring.setValue(discardedOffspring.getParent().getValue().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getValue()));
            discardedOffspring.setFactor(discardedOffspring.getParent().getFactor().multiply(discardedOffspring.getParentNodeConnection().getLocalNode().getFactor()));
        });
    }

    private void updateBodiesForNonImmediateTransitionBodyNodes(BodyNode extendableBodyNodeWithLargerConnection, TransitionNode transitionNode) {
        while (extendableBodyNodeWithLargerConnection != transitionNode.nextBodyNode) {
            updateActiveBodiesForNonImmediateTransitionBodyNodes(extendableBodyNodeWithLargerConnection);
            updateDiscardedBodiesForNonImmediateTransitionBodyNode(extendableBodyNodeWithLargerConnection);
            extendableBodyNodeWithLargerConnection = extendableBodyNodeWithLargerConnection.getLargerBodyNode();
        }
    }

    private void updateDiscardedBodiesForNonImmediateTransitionBodyNode(BodyNode extendableBodyNodeWithLargerConnection) {
        List<Body> updatedDiscardedBodies = new ArrayList<>();
        for (Body oldDiscardedBody : extendableBodyNodeWithLargerConnection.getDiscardedOffsprings()) {
            Body oldParent = oldDiscardedBody.getParent();
            oldParent.getDiscardedOffSprings().remove(oldDiscardedBody);
            ScientificNumber higherApiNodeBodyValue = largestExtendableBodyNode.getValue().multiply(oldParent.getValue());
            Body largerNodeActiveBody = transitionFromActiveBodies.get(higherApiNodeBodyValue);
            if (largerNodeActiveBody != null) {
                Body updatedDiscardedBody = extendableBodyNodeWithLargerConnection.getSmallestActiveParentNodeConnection().createBody(largerNodeActiveBody);
                oldParent.getDiscardedOffSprings().add(updatedDiscardedBody);
                updatedDiscardedBodies.add(updatedDiscardedBody);
            }
        }
        extendableBodyNodeWithLargerConnection.getDiscardedOffsprings().clear();
        extendableBodyNodeWithLargerConnection.getDiscardedOffsprings().addAll(updatedDiscardedBodies);
    }

    private void updateActiveBodiesForNonImmediateTransitionBodyNodes(BodyNode extendableBodyNodeWithLargerConnection) {
        List<Body> activeBodies = extendableBodyNodeWithLargerConnection.getActiveBodies();

        List<Body> updatedActiveBodies = new ArrayList<>();
        for (Body activeBody : activeBodies) {
            Body oldParent = activeBody.getParent();
            oldParent.getSuperiorOffSprings().remove(activeBody);
            ScientificNumber higherApiNodeBodyValue = largestExtendableBodyNode.getValue().multiply(oldParent.getValue());
            Body largerNodeActiveBody = transitionFromActiveBodies.get(higherApiNodeBodyValue);

            if (largerNodeActiveBody == null) {
                for (Body discardedOffspring : largestExtendableBodyNode.getDiscardedOffsprings()) {
                    if (discardedOffspring.getValue().isEqual(higherApiNodeBodyValue)) {
                        largerNodeActiveBody = discardedOffspring;
                    }
                }

                if (largerNodeActiveBody == null) {
                    largerNodeActiveBody = largestExtendableBodyNode.getSmallestActiveParentNodeConnection().createBody(oldParent);
                    log.debug("created offspring: {}", largerNodeActiveBody);
                } else {
                    log.debug("promoted discarded offspring: {}", largerNodeActiveBody);
                    largestExtendableBodyNode.getDiscardedOffsprings().remove(largerNodeActiveBody);
                }
                transitionFromActiveBodies.put(higherApiNodeBodyValue, largerNodeActiveBody);
            }

            oldParent.getSuperiorOffSprings().add(largerNodeActiveBody);
            Body updatedActiveBodyBody = extendableBodyNodeWithLargerConnection.getSmallestActiveParentNodeConnection().createBody(largerNodeActiveBody);
            largerNodeActiveBody.getSuperiorOffSprings().add(updatedActiveBodyBody);
            updatedActiveBodies.add(updatedActiveBodyBody);
        }

        if (!updatedActiveBodies.isEmpty()) {
            linkActiveBodies(extendableBodyNodeWithLargerConnection, updatedActiveBodies);
        }
    }

    private void updateActiveBodiesOfImmediateTransitionBodyNode(BodyNode transitionBodyNodeToReset) {
        List<Body> smallerNodeActiveBodies = smallestExtendableBodyNode.getActiveBodies();
        smallerNodeActiveBodies.forEach(smallerNodeActiveBody -> {
            smallerNodeActiveBody.setValue(smallerNodeActiveBody.getParent().getValue().multiply(smallestExtendableBodyNode.getValue()));
            smallerNodeActiveBody.setFactor(smallerNodeActiveBody.getParent().getFactor().multiply(smallestExtendableBodyNode.getFactor()));
            Body newTransitionActiveBody = transitionBodyNodeToReset.getSmallestActiveParentNodeConnection().createBody(smallerNodeActiveBody);
            smallerNodeActiveBody.getSuperiorOffSprings().add(newTransitionActiveBody);
            mergedFirstTransitionActiveBodies.add(newTransitionActiveBody);
        });

        List<Body> largerNodeActiveBodies = largestExtendableBodyNode.getActiveBodies();
        largerNodeActiveBodies.forEach(largerNodeActiveBody -> {
            largerNodeActiveBody.setValue(largerNodeActiveBody.getParent().getValue().multiply(largestExtendableBodyNode.getValue()));
            largerNodeActiveBody.setFactor(largerNodeActiveBody.getParent().getFactor().multiply(largestExtendableBodyNode.getFactor()));
            largerNodeActiveBody.setBodyNode(largestExtendableBodyNode);
            Body newTransitionActiveBody = transitionBodyNodeToReset.getLargestActiveParentNodeConnection().createBody(largerNodeActiveBody);
            largerNodeActiveBody.getSuperiorOffSprings().add(newTransitionActiveBody);
            transitionFromActiveBodies.put(largerNodeActiveBody.getValue(), largerNodeActiveBody);
            mergedFirstTransitionActiveBodies.add(newTransitionActiveBody);
        });
    }

    private void resetPncConnectionsWithoutNextBodyNode(TransitionNode transitionNode) {
        BodyNode immediateTransitionBodyNode = transitionNode.getSmallestExtendableBodyNode();
        reorganizePncStructureForImmediateTransitionBodyNode(immediateTransitionBodyNode);
        addNewApiPnsToNonImmediateTransitionNodes(transitionNode, immediateTransitionBodyNode.getLargerBodyNode());

        if (immediateTransitionBodyNode.getNextActiveParentNodeConnection() != null) {
            immediateTransitionBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(immediateTransitionBodyNode.getNextActiveParentNodeConnection());
            immediateTransitionBodyNode.getNextActiveParentNodeConnection().setJoiningParentBody(null);
            immediateTransitionBodyNode.setNextActiveParentNodeConnection(null);
        }
    }

    private void addNewApiPnsToNonImmediateTransitionNodes(TransitionNode transitionNode, BodyNode nonImmediateBodyNode) {
        while (nonImmediateBodyNode != transitionNode.nextBodyNode) {
            ParentNodeConnection pncToResetParent = nonImmediateBodyNode.getSmallestActiveParentNodeConnection();
            while (pncToResetParent != null) {
                pncToResetParent.getParentBodyProvider().getOffSpringPncs().remove(pncToResetParent);
                pncToResetParent.setParentBodyProvider(largestExtendableBodyNode);
                largestExtendableBodyNode.getOffSpringPncs().add(pncToResetParent);
                pncToResetParent = pncToResetParent.getNextPnc();
            }
            if (nonImmediateBodyNode.getNextActiveParentNodeConnection() != null) {
                nonImmediateBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(nonImmediateBodyNode.getNextActiveParentNodeConnection());
                nonImmediateBodyNode.setNextActiveParentNodeConnection(null);
            }
            nonImmediateBodyNode.setNextActiveParentNodeConnection(null);
            nonImmediateBodyNode = nonImmediateBodyNode.getLargerBodyNode();
        }

        if (transitionNode.getNextBodyNode().getNextActiveParentNodeConnection() != null) {
            transitionNode.getNextBodyNode().getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionNode.getNextBodyNode().getNextActiveParentNodeConnection());
            transitionNode.getNextBodyNode().setNextActiveParentNodeConnection(null);
        }
    }

    private void reorganizePncStructureForImmediateTransitionBodyNode(BodyNode transitionBodyNodeToReset) {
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
    }

    private void createApiNodeWithForcedNextBodyNodeForTransition() {
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        transitionNode.createNextBodyNode();
        createLowerLocalBodyNodesFromTransitionNode(transitionNode);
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

    private void createLowerLocalBodyNodesFromTransitionNode(TransitionNode transitionNode) {
        smallestExtendableBodyNode = transitionNode.getSmallestExtendableBodyNode();
        smallestExtendableBodyNode.setSmallerBodyNode(null);
        transitionNode.setSmallestExtendableBodyNode(smallestExtendableBodyNode.getLargerBodyNode());
        transitionNode.setSmallestProviderBodyNode(transitionNode.getSmallestExtendableBodyNode());
        transitionNode.getSmallestExtendableBodyNode().setSmallerBodyNode(null);
        smallestExtendableBodyNode.setLargerBodyNode(null);
        transitionNode.updateBodyNodeValueAndFactorWithoutFirstPrime();
        smallestExtendableBodyNode.setParentNode(this);
        smallestExtendableBodyNode.setBodyNodeId(transitionNode.getTransitionTo());
        smallestExtendableBodyNode.setValue(new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionNode.getTransitionTo()), 0));
        smallestExtendableBodyNode.setFactor(new ScientificNumber(transitionNode.getTransitionTo() + (double) 1, 0));
        largestExtendableBodyNode = smallestExtendableBodyNode;
        smallestProviderBodyNode = smallestExtendableBodyNode;
        provideNextBodyNode();
    }

    private void recreateActiveBodyForTransition(Body transitionActiveBody, ParentNodeConnection creatorPnc, BodyNode transitionBodyNode) {
        transitionActiveBody.setValue(transitionActiveBody.getParent().getValue().multiply(creatorPnc.getParentBodyProvider().getValue()));
        transitionActiveBody.setFactor(transitionActiveBody.getParent().getFactor().multiply(creatorPnc.getParentBodyProvider().getFactor()));

        Body newTransitionActiveBody = creatorPnc.createBody(transitionActiveBody);
        transitionActiveBody.getSuperiorOffSprings().add(newTransitionActiveBody);
        if (transitionBodyNode.getSmallestActiveBody() == null) {
            transitionBodyNode.setSmallestActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        } else {
            transitionBodyNode.getLargestActiveBody().setNextActiveBody(newTransitionActiveBody);
            newTransitionActiveBody.setPrevActiveBody(transitionBodyNode.getLargestActiveBody());
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        }
    }

    private class ApiNodeCreator {
        private final TreeMap<ScientificNumber, Body> transitionFromActiveBodies = new TreeMap<>();
        private final TreeSet<Body> mergedFirstTransitionActiveBodies = new TreeSet<>();
        private final TransitionNode transitionNode;
        private final BodyNode transitionToReconstruct;
        private final BodyNode lowerApiNode;
        private final ApiNode apiNode;
        //private final BodyNode higherApiNode;

        public ApiNodeCreator(TransitionNode transitionNode, ApiNode newApiNode) {
            this.transitionNode = transitionNode;
            transitionToReconstruct = null;
            apiNode = newApiNode;
            log.debug("NEW");

            transitionNode.updateBodyNodeValueAndFactorWithoutFirstPrime();
            if (transitionNode.getSmallestExtendableBodyNode().getBodyNodeId() == firstPrime.getIndex()) {
                lowerApiNode = transitionNode.getSmallestExtendableBodyNode();
                if (lowerApiNode.equals(transitionNode.getLargestExtendableBodyNode())) {
                    transitionNode.createNextBodyNode();
                }
                transitionNode.setSmallestExtendableBodyNode(lowerApiNode.getLargerBodyNode());
                transitionNode.setSmallestExtendableBodyNode(lowerApiNode.getLargerBodyNode());
                apiNode.smallestExtendableBodyNode = lowerApiNode;
                apiNode.smallestProviderBodyNode = lowerApiNode;
            } else if (transitionNode.getSmallestProviderBodyNode().getBodyNodeId() == firstPrime.getIndex()) {
                lowerApiNode = transitionNode.getSmallestProviderBodyNode();
                transitionNode.setSmallestExtendableBodyNode(lowerApiNode.getLargerBodyNode());
                apiNode.smallestProviderBodyNode = lowerApiNode;
            } else {
                lowerApiNode = Matrix.getDeactivatedBodyNodes(transitionNode).get(0);
            }
            lowerApiNode.getLargerBodyNode().setSmallerBodyNode(null);

            apiNode.largestExtendableBodyNode = BodyNode.builder().parentNode(apiNode).bodyNodeId(lowerApiNode.getBodyNodeId() + 1)
                    .value(lowerApiNode.getValue().multiply(firstPrime.getValue())).smallerBodyNode(lowerApiNode)
                    .factor(new ScientificNumber(lowerApiNode.getBodyNodeId() + 2, 0)).build();

            if (apiNode.smallestExtendableBodyNode == null) {
                apiNode.smallestExtendableBodyNode = apiNode.largestExtendableBodyNode;
            }
            if (apiNode.smallestProviderBodyNode == null) {
                apiNode.smallestProviderBodyNode = apiNode.largestExtendableBodyNode;
            }
        }

    }
}
