package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import com.hcn.db.DbBody;
import java.util.ArrayList;
import java.util.List;

@Getter @Setter @Builder @Slf4j
public class Body implements Comparable<Body>{

    private BodyNode bodyNode;
    private ScientificNumber value;
    private ScientificNumber factor;
    private Body parent;
    private final List<Body> acttiveOffsprings = new ArrayList<>();
    private final List<Body> offsprings = new ArrayList<>();
    private OffspringState offspringState;
    @Builder.Default
    private Integer tempId = null;
    private Body smallerBody;
    private Body largerBody;
    @Builder.Default
    private Body nextActiveBody = null;
    private DbBody dbBody;
    private ParentNodeConnection parentNodeConnection;

    public DbBody getDbBody() {
        if (dbBody == null) {
            dbBody = new DbBody(this);
        }
        return dbBody;
    }

    @Override
    public int compareTo(Body other) {
        return this.value.compareTo(other.value);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        buildChain(sb);
        sb.append(" v=").append(value).append(" f=").append(factor);
        return sb.toString();
    }

    public void buildChain(StringBuilder sb) {
        if (parent != null) {
            parent.buildChain(sb);
            sb.append(", ");
        }
        if (bodyNode.getParentNode() instanceof ApiNode apiNode) {
            sb.append("p").append(apiNode.firstPrime.getIndex()).append("^").append(bodyNode.getBodyNodeId());
        } else {
            sb.append("t").append(bodyNode.getBodyNodeId());
        }
    }

    public void deletedDeactivatedBodyDuringExtension() {

        //log.info("TBH this should not really happen {}", this);
        //bodyNode.deleteActiveBody(this);
    }


    public void createPowerGroups(HcnGenerator hcnGenerator) {
        if (parent != null) {
            parent.createPowerGroups(hcnGenerator);
            int currentPower = hcnGenerator.getPowerGroupPowers().get(hcnGenerator.getPowerGroupPowers().size() - 1);
            if (bodyNode.getParentNode() instanceof ApiNode apiNode) {
                if (bodyNode.getBodyNodeId() < currentPower) {
                    hcnGenerator.getPowerGroupPowers().add(bodyNode.getBodyNodeId());
                    hcnGenerator.getPowerGroupIndexes().add(apiNode.firstPrime.getIndex());
                }
            } else {
                TransitionNode transitionNode = (TransitionNode) bodyNode.getParentNode();
                if (transitionNode.getTransitionFrom() < currentPower) {
                    if (transitionNode.firstPrime.getIndex() < bodyNode.getBodyNodeId()) {
                        hcnGenerator.getPowerGroupPowers().add(transitionNode.getTransitionFrom());
                        hcnGenerator.getPowerGroupIndexes().add(transitionNode.firstPrime.getIndex());
                    }
                }
                hcnGenerator.getPowerGroupPowers().add(transitionNode.getTransitionTo());
                hcnGenerator.getPowerGroupIndexes().add(bodyNode.getBodyNodeId());
            }
        } else {
            hcnGenerator.getPowerGroupPowers().add(bodyNode.getBodyNodeId());
            hcnGenerator.getPowerGroupIndexes().add(0);
        }
    }

    public void delete() {

        //log.debug("delete {}, acttiveOffsprings: {}", this, acttiveOffsprings);
        if (acttiveOffsprings.isEmpty()) {
            offspringState = OffspringState.POLLED_OFFSPRING;
            if (bodyNode.getParentNode().getSmallestActiveBody().equals(this)) {
                //log.debug("getSmallestActiveBody body {}", this);
                bodyNode.getParentNode().setSmallestActiveBody(bodyNode.getParentNode().getSmallestActiveBody().largerBody);
            }
            if (bodyNode.getSmallestActiveBody() != null) {
                bodyNode.setSmallestActiveBody(bodyNode.getSmallestActiveBody().nextActiveBody);
            }

            if (parent != null) {
                //log.debug("delete parent of {}", this);
                parentNodeConnection.decreaseActiveBodyCounter();
                parent.acttiveOffsprings.remove(this);
                if (parent.acttiveOffsprings.isEmpty()) {
                    parent.delete();
                }
            }
        } else {
            //log.debug("Deleting {} with existing offspring", this);
            /*
            if (getLastOffspring().offspringState.equals(OffspringState.DEADEND_OFFSPRING)) {
                offspringState = OffspringState.DEADEND_OFFSPRING;
                while (OffspringState.DEADEND_OFFSPRING.equals(bodyNode.getParentNode().getSmallestActiveBody().offspringState)) {
                    bodyNode.getParentNode().setSmallestActiveBody(bodyNode.getParentNode().getSmallestActiveBody().largerBody);
                }
                if (parent != null) { parent.delete(); }
            }

             */
        }

        if (bodyNode.getSmallestActiveBody() == null) {
            //log.debug("delete bodyNode {}", bodyNode);
            if (bodyNode.getParentNode().getSmallestActiveBodyNode().equals(bodyNode)) {
                bodyNode.getParentNode().setSmallestActiveBodyNode(bodyNode.getLargerBodyNode());
            }
        }
    }

    public Body getOffspringByBodyNode(BodyNode nextBodyNode) {
        for (Body offspring : offsprings) {
            if (offspring.bodyNode.equals(nextBodyNode)) {
                return offspring;
            }
        }
        return null;
    }
}
