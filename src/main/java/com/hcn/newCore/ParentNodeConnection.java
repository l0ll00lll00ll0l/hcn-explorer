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
    private final BodyNode parentBodyProvider;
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
        if (localNode.getNextActiveParentNodeConnection() == null) {
            if (parentBodyProvider.getLargerBodyNode() != null) {
                localNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(localNode)
                        .parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build());
                parentBodyProvider.getLargerBodyNode().getOffSpringPncs().add(localNode.getNextActiveParentNodeConnection());
            }
        }

        if (localNode.getNextActiveParentNodeConnection() != null) {
            if (localNode.getNextActiveParentNodeConnection().joiningParentBody == null) {
                if (localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody() != null) {
                    localNode.getNextActiveParentNodeConnection().joiningParentBody = localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody();
                }
            }

            if (localNode.getNextActiveParentNodeConnection().joiningParentBody != null) {
                ScientificNumber joiningValue = localNode.getNextActiveParentNodeConnection().calculateJoiningValue();
                if (joiningValue.isNotBiggerThan(valueLimit)) {
                    nextPnc = localNode.getNextActiveParentNodeConnection();
                    localNode.setNextActiveParentNodeConnection(null);
                    nextPnc.createBody(nextPnc.parentBodyProvider.getSmallestActiveBody());
                    localNode.setLargeestActiveParentNodeConnection(nextPnc);
                    if (localNode.getSmallestActiveParentNodeConnection() == null) {
                        localNode.setSmallestActiveParentNodeConnection(nextPnc);
                    }
                    generatedBodies.add(nextPnc.limitBody);
                    //log.debug("  nextPnc joined with {}", nextPnc.limitBody);
                    nextPnc.attemptNextPnc(valueLimit, generatedBodies);
                }
            }
        }
    }

    public ScientificNumber calculateJoiningValue() {
        return joiningParentBody.getValue().multiply(localNode.getValue());
    }

    public void generateBodies(ScientificNumber valueLimit, List<Body> generatedBodies) {

        //log.debug("   - PNC {}", limitBody);
        if (limitBody != null) {
            //log.debug("   - PNC na {}", limitBody.getParent().getNextActiveBody());
            if (limitBody.getParent().getNextActiveBody() != null) {
                Body parentBody = limitBody.getParent().getNextActiveBody();
                ScientificNumber extensionLimit = valueLimit.divide(localNode.getValue());
                //log.debug("   generating bodies for bodyNode {} at {} extensionLimit: {}", parentBody, this, extensionLimit);
                while (parentBody != null && parentBody.getValue().isNotBiggerThan(extensionLimit)) {
                    generatedBodies.add(createBody(parentBody));
                    parentBody = parentBody.getNextActiveBody();
                }
            } else {
                if (!parentBodyProvider.isExtendable()) {
                    //log.debug("   - PNC parentBodyProvider {} is not extendable", parentBodyProvider);
                    parentBodyProvider.deletePcnConnection(this);
                    if (localNode.getSmallestActiveParentNodeConnection().equals(this)) {
                        localNode.setSmallestActiveParentNodeConnection(nextPnc);
                    } else {
                        log.error("THIS SHOULD NOOOOT HAPPEN I RECKON {}", this);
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
