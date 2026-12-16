package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;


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
        boolean transitionFromBodyNodeIsRequired = false;
        prevMatrixNode = lastApiNode;
        nextMatrixNode = lastApiNode.nextMatrixNode;
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        firstPrime = transitionNode.firstPrime;
        prevMatrixNode.setNextMatrixNode(this);
        nextMatrixNode.setPrevMatrixNode(this);
        lastApiNode = this;
        limitBody = null;

        if (transitionNode.getSmallestActiveBodyNode().getBodyNodeId() == firstPrime.getIndex()) {
            //log.info("ApiNode with index {} created", firstPrime.getIndex());

            transitionFromBodyNodeIsRequired = false;

            if (transitionNode.getSmallestActiveBodyNode().equals(transitionNode.getLargestActiveBodyNode())) {
                transitionNode.createNextBodyNode();
            } else {
                transitionFromBodyNodeIsRequired = true;
            }

            smallestActiveBodyNode = transitionNode.getSmallestActiveBodyNode();
            smallestActiveBodyNode.setSmallerBodyNode(null);
            transitionNode.setSmallestActiveBodyNode(smallestActiveBodyNode.getLargerBodyNode());
            transitionNode.getSmallestActiveBodyNode().setSmallerBodyNode(null);
            smallestActiveBodyNode.setLargerBodyNode(null);
            transitionNode.updateBodyNodeValueAndFactorWithoutFirstPrime();
            transitionNode.setFirstPrime(transitionNode.getFirstPrime().getNextPrime());

            //smallestActiveBodyNode = transitionNode.releaseSmallestActiveBodyNodeForApiNodeCreation();
            smallestActiveBodyNode.setParentNode(this);
            smallestActiveBodyNode.setBodyNodeId(transitionNode.getTransitionTo());
            smallestActiveBodyNode.setValue(new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionNode.getTransitionTo()), 0));
            smallestActiveBodyNode.setFactor(new ScientificNumber(transitionNode.getTransitionTo() + 1, 0));
            largestActiveBodyNode = smallestActiveBodyNode;
            provideNextBodyNode();

            BodyNode transitionBodyNodeToReset = transitionNode.getSmallestActiveBodyNode();

            if (transitionFromBodyNodeIsRequired) {
                createNextBodyNode();

                ParentNodeConnection toBeLargerPnc = transitionBodyNodeToReset.getFirstPnc();
                ParentNodeConnection largestBodyNodePnc = ParentNodeConnection.builder().localNode(largestActiveBodyNode).prevPnc(null).parentBodyProvider(toBeLargerPnc.getParentBodyProvider()).limitBody(null).hasActiveOffspring(toBeLargerPnc.isHasActiveOffspring()).nextPnc(null).build();
                largestActiveBodyNode.setFirstPnc(largestBodyNodePnc);
                largestActiveBodyNode.setSmallestActiveParentNodeConnection(largestBodyNodePnc);
                largestActiveBodyNode.setLargeestActiveParentNodeConnection(largestBodyNodePnc);
                largestBodyNodePnc.getParentBodyProvider().getOffSpringPncs().add(largestBodyNodePnc);

                toBeLargerPnc.getParentBodyProvider().getOffSpringPncs().remove(toBeLargerPnc);
                ParentNodeConnection smallPnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(null).parentBodyProvider(smallestActiveBodyNode).limitBody(null).hasActiveOffspring(true).nextPnc(toBeLargerPnc).build();
                transitionBodyNodeToReset.setFirstPnc(smallPnc);
                transitionBodyNodeToReset.setSmallestActiveParentNodeConnection(smallPnc);
                smallestActiveBodyNode.getOffSpringPncs().add(smallPnc);
                largestActiveBodyNode.getOffSpringPncs().add(toBeLargerPnc);
                transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(smallPnc);
                if (transitionBodyNodeToReset.getNextActiveParentNodeConnection() != null) {
                    transitionBodyNodeToReset.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionBodyNodeToReset.getNextActiveParentNodeConnection());
                    transitionBodyNodeToReset.getNextActiveParentNodeConnection().setJoiningParentBody(null);
                    transitionBodyNodeToReset.setNextActiveParentNodeConnection(null);
                }
                valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestActiveBodyNode().getValue());
                //ParentNodeConnection largePnc = ParentNodeConnection.builder().localNode(transitionBodyNodeToReset).prevPnc(smallPnc).parentBodyProvider(largestActiveBodyNode).limitBody(null).hasActiveOffspring(transitionBodyNodeToReset.getSmallestActiveBody() == null ? false : true).build();
                //smallPnc.setNextPnc(largePnc);
                //largestActiveBodyNode.getOffSpringPncs().add(largePnc);
                transitionBodyNodeToReset.setLargeestActiveParentNodeConnection(toBeLargerPnc);

                Body existingTransitionActiveBody = transitionBodyNodeToReset.getSmallestActiveBody();
                Body newTransitionActiveBody = smallestActiveBodyNode.getSmallestActiveBody();

                Body nextActiveBody = determineNextBody(newTransitionActiveBody, existingTransitionActiveBody);

                while (nextActiveBody != null) {

                    if (nextActiveBody.equals(newTransitionActiveBody)) {
                        updateActiveBody(newTransitionActiveBody, smallPnc, transitionNode.getSmallestActiveBodyNode());
                        limitBody = newTransitionActiveBody;
                        log.debug("  -1- {}", limitBody);
                        newTransitionActiveBody = newTransitionActiveBody.getNextActiveBody();
                    } else {
                        updateActiveBody(existingTransitionActiveBody, largestBodyNodePnc, transitionNode.getSmallestActiveBodyNode());
                        limitBody = existingTransitionActiveBody;
                        log.debug("  -2- {}", limitBody);
                        existingTransitionActiveBody = existingTransitionActiveBody.getNextActiveBody();
                    }

                    nextActiveBody = determineNextBody(newTransitionActiveBody, existingTransitionActiveBody);
                }

                /*
                List<Body> updatedDiscards = new ArrayList<>();
                transitionBodyNodeToReset.getDiscardedOffsprings().forEach(discardedOffspring -> {
                    updatedDiscards.add(updateDiscardedBody(discardedOffspring, largestBodyNodePnc, transitionNode.getSmallestActiveBodyNode()));
                });
                transitionBodyNodeToReset.getDiscardedOffsprings().clear();
                transitionBodyNodeToReset.getDiscardedOffsprings().addAll(updatedDiscards);

                smallestActiveBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
                    transitionBodyNodeToReset.getDiscardedOffsprings().add(updateDiscardedBody(discardedOffspring, smallPnc, transitionNode.getSmallestActiveBodyNode()));
                });


                 */

            } else {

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
                valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestActiveBodyNode().getValue());

                Body transitionActiveBody = smallestActiveBodyNode.getSmallestActiveBody();
                //log.debug("active bodies: {}", Matrix.GUIgetActiveBodies(smallestActiveBodyNode));
                while (transitionActiveBody != null) {
                    updateActiveBody(transitionActiveBody, smallPnc, transitionNode.getSmallestActiveBodyNode());
                    limitBody = transitionActiveBody;
                    transitionActiveBody = transitionActiveBody.getNextActiveBody();
                }
                /*
                smallestActiveBodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
                    updateDiscardedBody(discardedOffspring, smallPnc, transitionNode.getSmallestActiveBodyNode());
                });

                 */
            }
        }


        if (transitionNode.getLimitBody().getBodyNode().equals(smallestActiveBodyNode)) {
            transitionNode.limitBody = nextMatrixNode.getSmallestActiveBodyNode().getLargestActiveBody();
            log.debug("HERE?? {}", transitionNode.limitBody);
            log.debug("HERE?? limitBody {}", limitBody);
            log.debug("HERE?? smallest {}, largest {}", transitionNode.getSmallestActiveBodyNode().getSmallestActiveBody(), transitionNode.getSmallestActiveBodyNode().getLargestActiveBody());
            log.debug("HERE?? largestActiveBodyNode {}, getLargestActiveBody: {}", largestActiveBodyNode, largestActiveBodyNode.getLargestActiveBody());
            log.debug("HERE?? getSmallestActiveParentNodeConnection {}", largestActiveBodyNode.getSmallestActiveParentNodeConnection());
        }
    }

    private static Body determineNextBody(Body newTransitionActiveBody, Body existingTransitionActiveBody) {
        if (existingTransitionActiveBody == null) {if (newTransitionActiveBody == null) {return null;}return newTransitionActiveBody;}
        if (newTransitionActiveBody == null) {return existingTransitionActiveBody;}
        return newTransitionActiveBody.getValue().isSmallerThan(existingTransitionActiveBody.getValue()) ? newTransitionActiveBody : existingTransitionActiveBody;
    }

    private void updateActiveBody(Body transitionActiveBody, ParentNodeConnection creatorPnc, BodyNode transitionBodyNode) {
        transitionActiveBody.setValue(transitionActiveBody.getParent().getValue().multiply(creatorPnc.getParentBodyProvider().getValue()));
        transitionActiveBody.setFactor(transitionActiveBody.getParent().getFactor().multiply(creatorPnc.getParentBodyProvider().getFactor()));
        log.debug("transitionActiveBody: {}", transitionActiveBody);

        Body newTransitionActiveBody = creatorPnc.createBody(transitionActiveBody);
        log.debug("newTransitionActiveBody: {}", newTransitionActiveBody);
        if (transitionBodyNode.getSmallestActiveBody() == null) {
            log.debug("1");
            transitionBodyNode.setSmallestActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        } else {
            log.debug("2");
            transitionBodyNode.getLargestActiveBody().setNextActiveBody(newTransitionActiveBody);
            transitionBodyNode.setLargestActiveBody(newTransitionActiveBody);
        }
    }

    private Body updateDiscardedBody(Body discardedBody, ParentNodeConnection creatorPnc, BodyNode transitionBodyNode) {
        discardedBody.setValue(discardedBody.getParent().getValue().multiply(creatorPnc.getParentBodyProvider().getValue()));
        discardedBody.setFactor(discardedBody.getParent().getFactor().multiply(creatorPnc.getParentBodyProvider().getFactor()));
        log.debug("discardedBody: {}", discardedBody);

        Body newDiscardedBody = creatorPnc.createBody(discardedBody);
        log.debug("newDiscardedBody: {}", newDiscardedBody);

        return newDiscardedBody;
        //transitionBodyNode.getDiscardedOffsprings().add(newDiscardedBody);
        //discardedBody.setValue(discardedBody.getParent().getValue().multiply(creatorPnc.getParentBodyProvider().getValue()));
        //discardedBody.setFactor(discardedBody.getParent().getFactor().multiply(creatorPnc.getParentBodyProvider().getFactor()));
    }
}
