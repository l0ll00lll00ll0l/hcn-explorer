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

    private static List<Body> bodyBuffer = new ArrayList<>();
    public static List<Body> getBodyBuffer() {return bodyBuffer;}
    public static void setBodyBuffer(List<Body> newBodyBuffer) {bodyBuffer = newBodyBuffer;}
    public static void reset() { bodyBuffer.clear(); }

    private BodyNode bodyNode;
    private ScientificNumber value;
    private ScientificNumber factor;
    private Body parent;
    private final List<BodyNode> superiorOffSprings = new ArrayList<>();
    private final List<BodyNode> discardedOffSprings = new ArrayList<>();
    @Builder.Default
    private Integer tempId = null;
    @Builder.Default
    private Body nextActiveBody = null;
    @Builder.Default
    private Body prevActiveBody = null;
    private DbBody dbBody;
    @Builder.Default
    private boolean extendable = true;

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

    public boolean isRecorder() {
        return nextActiveBody != null || prevActiveBody != null || this.equals(bodyNode.getParentNode().getSmallestActiveBody());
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

    public void deactivate() {
        extendable = false;
        bodyNode.decreaseActiveOffspringCounter();

        if (this.equals(bodyNode.getParentNode().getSmallestActiveBody())) {
            while (bodyNode.getParentNode().getSmallestActiveBody() != null && !bodyNode.getParentNode().getSmallestActiveBody().extendable) {
                bodyNode.getParentNode().setSmallestActiveBody(bodyNode.getParentNode().getSmallestActiveBody().getNextActiveBody());
            }
        }
    }
}
