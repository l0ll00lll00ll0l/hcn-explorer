package com.hcn.newCore;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import lombok.extern.slf4j.Slf4j;

import java.util.TreeSet;


@Getter @Setter @SuperBuilder @Slf4j
public class ApiNode extends MatrixNode {

    private static ApiNode lastApiNode;

    public static ApiNode getLastApiNode() {return lastApiNode;}

    public static void initialize() {
        lastApiNode = ApiNode.builder().prevMatrixNode(null).factorLimit(new ScientificNumber(2, 0)).build();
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

        /*
        if (nextMatrixNode != null) {
            BodyNode extendableOffspringBody = nextMatrixNode.smallestActiveBodyNode;

            while (extendableOffspringBody != null) {
                if (extendableOffspringBody.isExtendable()) {
                    if (nextMatrixNode instanceof TransitionNode nextTransitionNode) {
                        if (extendableOffspringBody.getBodyNodeId() == nextTransitionNode.firstPrime.getIndex() ||
                                largestActiveBodyNode.getBodyNodeId() >= nextTransitionNode.getTransitionFrom()) {
                            extendableOffspringBody.getActiveParentProviderConnections().add(largestActiveBodyNode);
                        }
                    } else {
                        if (extendableOffspringBody.getBodyNodeId() <= largestActiveBodyNode.getBodyNodeId()) {
                            extendableOffspringBody.getActiveParentProviderConnections().add(largestActiveBodyNode);
                        }
                    }
                }
                extendableOffspringBody = extendableOffspringBody.getLargerBodyNode();
            }
        }
         */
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
        provideNextBodyNode();
        //log.debug(" createNextBodyNode bodyNode {} activated", largestActiveBodyNode);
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
        //log.debug("API Node is creating");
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
            //limitBody = smallestActiveBodyNode.getLastCreatedBody();

            //generateBodies();
            //log.debug("smallestActiveBodyNode moved {}", largestActiveBodyNode);

            transitionNode.smallestActiveBodyNode.setSmallestActiveParentNodeConnection(ParentNodeConnection.builder().localNode(transitionNode.smallestActiveBodyNode)
                    .prevPnc(null).parentBodyProvider(smallestActiveBodyNode).limitBody(null).build());
            updateBodyChainAtApiNodeCreation();

        }

        //extendMatrix(transitionNode.factorLimit.divide(transitionNode.getSmallestActiveBodyNode().getFactor()));
        //extendMatrix(transitionNode.factorLimit);
    }

    public void updateBodyChainAtApiNodeCreation() {

        TreeSet<Body> localBodies = new TreeSet<>();

        Body offspringBody = nextMatrixNode.getSmallestActiveBody();
        while (offspringBody != null) {

            if (offspringBody.getBodyNode().equals(smallestActiveBodyNode)) {
                //log.debug("create body with released bodyNode");
                localBodies.add(offspringBody);

                Body replaceBodyForNextMatrixNode = nextMatrixNode.getSmallestActiveBodyNode().createBody(offspringBody, nextMatrixNode.getSmallestActiveBodyNode().getSmallestActiveParentNodeConnection());
                nextMatrixNode.getSmallestActiveBodyNode().getSmallestActiveParentNodeConnection().increaseActiveBodyCounter();
                //nextMatrixNode.getSmallestActiveBodyNode().increaseActiveOffspringCounter();
                offspringBody.getActtiveOffsprings().add(replaceBodyForNextMatrixNode);

                if (nextMatrixNode.getSmallestActiveBodyNode().getSmallestActiveBody() == null) {
                    nextMatrixNode.getSmallestActiveBodyNode().setSmallestActiveBody(replaceBodyForNextMatrixNode);
                    nextMatrixNode.getSmallestActiveBodyNode().setLargestActiveBody(replaceBodyForNextMatrixNode);
                } else {
                    nextMatrixNode.getSmallestActiveBodyNode().getLargestActiveBody().setNextActiveBody(replaceBodyForNextMatrixNode);
                    nextMatrixNode.getSmallestActiveBodyNode().setLargestActiveBody(replaceBodyForNextMatrixNode);
                }

                if (offspringBody.getSmallerBody() != null) {
                    offspringBody.getSmallerBody().setLargerBody(replaceBodyForNextMatrixNode);
                    replaceBodyForNextMatrixNode.setSmallerBody(offspringBody.getSmallerBody());
                } else {
                    nextMatrixNode.setSmallestActiveBody(replaceBodyForNextMatrixNode);
                    replaceBodyForNextMatrixNode.setSmallerBody(null);
                }

                if (nextMatrixNode.smallestActiveBody.equals(offspringBody)) {
                    //log.debug("nextMatrixNode.setSmallestActiveBody: {}", replaceBodyForNextMatrixNode);
                    nextMatrixNode.setSmallestActiveBody(replaceBodyForNextMatrixNode);
                }

                if (nextMatrixNode.getLimitBody().equals(offspringBody)) {
                    //log.debug("nextMatrixNode.getLimitBody: {}", replaceBodyForNextMatrixNode);
                    nextMatrixNode.setLimitBody(replaceBodyForNextMatrixNode);
                }

                if (offspringBody.getLargerBody() != null) {
                    offspringBody.getLargerBody().setSmallerBody(replaceBodyForNextMatrixNode);
                    replaceBodyForNextMatrixNode.setLargerBody(offspringBody.getLargerBody());
                } else {
                    replaceBodyForNextMatrixNode.setLargerBody(null);
                }

                nextMatrixNode.smallestActiveBodyNode.getSmallestActiveParentNodeConnection().setLimitBody(replaceBodyForNextMatrixNode);

            } else {
                //TODO yet to implement
                //log.debug("update body with non-released bodyNode");
            }

            offspringBody = offspringBody.getLargerBody();
        }

        //log.debug("localBodies.size(): {}", localBodies.size());
        if (localBodies.size() == 1) {
            smallestActiveBody = localBodies.first();
            limitBody = smallestActiveBody;
            //log.debug("getSmallestActiveParentNodeConnection: {}", smallestActiveBodyNode.getSmallestActiveParentNodeConnection());
        } else {
            Body prevBody = null;
            for (Body localBody : localBodies) {
                if (prevBody == null) {
                    smallestActiveBody = localBody;
                    localBody.setSmallerBody(null);
                    prevBody = localBody;
                } else {
                    prevBody.setLargerBody(localBody);
                    localBody.setSmallerBody(prevBody);
                    prevBody = localBody;
                }
                limitBody = localBody;
            }

        }

        factorLimit = limitBody.getFactor();
        //log.debug("smallestActiveBody: {} ...............................................", smallestActiveBody);
    }
}
