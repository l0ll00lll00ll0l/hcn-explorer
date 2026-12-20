package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Getter
@Setter
@Builder
@Slf4j
public class ParentNodeConnection {

    private BodyNode localNode;
    private BodyNode parentBodyProvider;
    private final ParentNodeConnection prevPnc;
    private Body limitBody;
    @Builder.Default
    private ParentNodeConnection nextPnc = null;
    @Builder.Default
    private Body joiningParentBody = null;
    @Builder.Default
    private boolean hasActiveOffspring = false;

    @Override
    public String toString() {
        return parentBodyProvider + "-" + localNode + " limitBody: " + limitBody + " (" + hasActiveOffspring + ")";
    }

    public void attemptNextPnc(ScientificNumber valueLimit, List<Body> generatedBodies) {
        if (ensureNextPncExists() && isJoiningParentBodyDetermined()) {
            ScientificNumber joiningValue = localNode.getNextActiveParentNodeConnection().calculateJoiningValue();
            if (joiningValue.isNotBiggerThan(valueLimit)) {
                nextPnc = localNode.getNextActiveParentNodeConnection();
                localNode.setNextActiveParentNodeConnection(null);
                nextPnc.createBody(nextPnc.parentBodyProvider.getSmallestActiveBody());
                localNode.setLargestActiveParentNodeConnection(nextPnc);
                if (localNode.getSmallestActiveParentNodeConnection() == null) {
                    localNode.setSmallestActiveParentNodeConnection(nextPnc);
                }
                generatedBodies.add(nextPnc.limitBody);
                nextPnc.attemptNextPnc(valueLimit, generatedBodies);
            }
        }
    }

    private boolean ensureNextPncExists() {
        if (localNode.getNextActiveParentNodeConnection() == null) {
            if (parentBodyProvider.getLargerBodyNode() != null) {
                localNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(localNode)
                        .parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build());
                parentBodyProvider.getLargerBodyNode().getOffSpringPncs().add(localNode.getNextActiveParentNodeConnection());
                return true;
            } else {return false;}
        } else {return true;}
    }

    private boolean isJoiningParentBodyDetermined() {
        if (localNode.getNextActiveParentNodeConnection().joiningParentBody == null) {
            if (localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody() != null) {
                localNode.getNextActiveParentNodeConnection().joiningParentBody = localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody();
                return true;
            } else {return false;}}
        else {return true;}
    }

    public ScientificNumber calculateJoiningValue() {
        return joiningParentBody.getValue().multiply(localNode.getValue());
    }

    public void generateBodies(ScientificNumber valueLimit, List<Body> generatedBodies) {

        if (limitBody != null) {
            if (limitBody.getParent().getNextActiveBody() != null) {
                Body parentBody = limitBody.getParent().getNextActiveBody();
                ScientificNumber extensionLimit = valueLimit.divide(localNode.getValue());
                while (parentBody != null && parentBody.getValue().isNotBiggerThan(extensionLimit)) {
                    generatedBodies.add(createBody(parentBody));
                    parentBody = parentBody.getNextActiveBody();
                }
            } else {
                if (!parentBodyProvider.isExtendable()) {
                    parentBodyProvider.getOffSpringPncs().remove(this);
                    parentBodyProvider.deactivate();
                    if (localNode.getSmallestActiveParentNodeConnection().equals(this)) {
                        localNode.setSmallestActiveParentNodeConnection(nextPnc);
                    }
                }
            }
        }
    }

    public boolean isExtendable() {
        return limitBody == null || limitBody.getParent().getNextActiveBody() != null || parentBodyProvider.isExtendable();
    }

    public Body createBody(Body parentBody) {
        limitBody = Body.builder().bodyNode(localNode).parent(parentBody)
                .value(localNode.getValue().multiply(parentBody.getValue()))
                .factor(localNode.getFactor().multiply(parentBody.getFactor())).parentNodeConnection(this).build();
        parentBody.getOffsprings().add(limitBody);
        return limitBody;
    }
}
