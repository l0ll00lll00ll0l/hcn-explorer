package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;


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
        lastApiNode.limitBody = Body.builder().bodyNode(lastApiNode.smallestActiveBodyNode ).parent(null).value(new ScientificNumber(2, 0)).factor(new ScientificNumber(2, 0)).smallerBody(null).largerBody(null).build();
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
        //log.debug("parentCandidate: {} , nextBodyNode: {}", parentCandidate.getBodyNode().getBodyNodeId(), nextBodyNode.getBodyNodeId());
        return parentCandidate.getBodyNodeId() >= nextBodyNode.getBodyNodeId();
    }

    @Override
    public boolean isBodySuitableForBodyNode(Body previousParentBody, BodyNode bodyNode) {
        //log.debug("previousParentBody: {}, bodyNode: {}",previousParentBody, bodyNode);
        if (previousParentBody.getBodyNode().getBodyNodeId() < bodyNode.getBodyNodeId()) return false;
        return true;
    }


    public void create() {
        prevMatrixNode = lastApiNode;
        nextMatrixNode = lastApiNode.nextMatrixNode;
        TransitionNode transitionNode = (TransitionNode) nextMatrixNode;
        firstPrime = transitionNode.firstPrime;
        prevMatrixNode.setNextMatrixNode(this);
        nextMatrixNode.setPrevMatrixNode(this);
        lastApiNode = this;

        if (transitionNode.getSmallestActiveBodyNode().getBodyNodeId() == firstPrime.getIndex()) {
            smallestActiveBodyNode = transitionNode.releaseSmallestActiveBodyNodeForApiNodeCreation();
            smallestActiveBodyNode.setParentNode(this);
            smallestActiveBodyNode.setBodyNodeId(transitionNode.getTransitionTo());
            smallestActiveBodyNode.setValue(new ScientificNumber(Math.pow(firstPrime.getIntValue(), transitionNode.getTransitionTo()), 0));
            smallestActiveBodyNode.setFactor(new ScientificNumber(transitionNode.getTransitionTo() + 1, 0));
            largestActiveBodyNode = smallestActiveBodyNode;
            provideNextBodyNode();
            ParentNodeConnection pnc = ParentNodeConnection.builder().localNode(transitionNode.smallestActiveBodyNode).prevPnc(null).parentBodyProvider(smallestActiveBodyNode).limitBody(null).hasActiveOffspring(true).build();
            transitionNode.smallestActiveBodyNode.setFirstPnc(pnc);
            transitionNode.smallestActiveBodyNode.setSmallestActiveParentNodeConnection(pnc);
            smallestActiveBodyNode.getOffSpringPncs().add(pnc);
            transitionNode.smallestActiveBodyNode.setLargeestActiveParentNodeConnection(pnc);
            if (transitionNode.smallestActiveBodyNode.getNextActiveParentNodeConnection() != null) {
                transitionNode.smallestActiveBodyNode.getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs().remove(transitionNode.smallestActiveBodyNode.getNextActiveParentNodeConnection());
                transitionNode.smallestActiveBodyNode.setNextActiveParentNodeConnection(null);
            }
            transitionNode.smallestActiveBodyNode.setJoiningParentBody(null);
            valueLimit = transitionNode.getValueLimit().divide(transitionNode.getSmallestActiveBodyNode().getValue());
            limitBody = transitionNode.getLimitBody();
            nextMatrixNode.limitBody = nextMatrixNode.getSmallestActiveBodyNode().getSmallestActiveParentNodeConnection().createBody(limitBody);
            nextMatrixNode.getSmallestActiveBodyNode().setSmallestActiveBody(nextMatrixNode.limitBody);
            nextMatrixNode.getSmallestActiveBodyNode().setLargestActiveBody(nextMatrixNode.limitBody);
        }

        if (transitionNode.nextMatrixNode == null) {
            List<Body> updatedBodies = new ArrayList<>();
            Body.getBodyBuffer().forEach(bufferBodyToUpdate -> {
                BodyNode lastBodyNode = bufferBodyToUpdate.getBodyNode();
                if (lastBodyNode.getParentNode() instanceof ApiNode) {
                    Body updatedBody = transitionNode.smallestActiveBodyNode.getSmallestActiveParentNodeConnection().createBody(bufferBodyToUpdate);
                    updatedBodies.add(updatedBody);
                }
            });
            Body.setBodyBuffer(updatedBodies);
        }
    }
}
