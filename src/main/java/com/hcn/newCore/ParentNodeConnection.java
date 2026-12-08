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

    private final BodyNode localNode;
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
            //log.debug("create nextPnc, parentBodyProvider.getLargerBodyNode(): {}", parentBodyProvider.getLargerBodyNode());
            if (parentBodyProvider.getLargerBodyNode() != null) {
                localNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(localNode)
                        .parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build());
                parentBodyProvider.getLargerBodyNode().getOffSpringPncs().add(localNode.getNextActiveParentNodeConnection());
                //log.debug(" - pnc: {}, ", localNode.getNextActiveParentNodeConnection());
            }
        }

        if (localNode.getNextActiveParentNodeConnection() != null) {
            if (localNode.getNextActiveParentNodeConnection().joiningParentBody == null) {
                //log.debug("  getSmallestActiveBody: {}", localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody());
                if (localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody() != null) {
                    localNode.getNextActiveParentNodeConnection().joiningParentBody = localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody();
                }
            }

            if (localNode.getNextActiveParentNodeConnection().joiningParentBody != null) {
                ScientificNumber joiningValue = localNode.getNextActiveParentNodeConnection().calculateJoiningValue();
                //log.debug("  joiningValue: {} valueLimit: {}", joiningValue, valueLimit);
                if (joiningValue.isNotBiggerThan(valueLimit)) {
                    nextPnc = localNode.getNextActiveParentNodeConnection();
                    localNode.setNextActiveParentNodeConnection(null);
                    nextPnc.createBody(nextPnc.parentBodyProvider.getSmallestActiveBody());
                    localNode.setLargeestActiveParentNodeConnection(nextPnc);
                    generatedBodies.add(nextPnc.limitBody);
                    log.debug("  created body: {}", nextPnc.limitBody);
                    nextPnc.attemptNextPnc(valueLimit, generatedBodies);
                }
            }
        }
    }

    public ScientificNumber calculateJoiningValue() {
        return joiningParentBody.getValue().multiply(localNode.getValue());
    }

    public void generateBodies(ScientificNumber valueLimit, List<Body> generatedBodies) {
        log.debug("generateBodies, valueLimit: {}, pnc: {}", valueLimit, this);
        if (limitBody != null) {
            log.debug("  limitBody: {}", limitBody);
            if (limitBody.getParent().getNextActiveBody() != null) {
                log.debug("  getNextActiveBody: {}", limitBody.getParent().getNextActiveBody());
                Body parentBody = limitBody.getParent().getNextActiveBody();
                ScientificNumber extensionLimit = valueLimit.divide(localNode.getValue());
                //log.debug("  extensionLimit: {}", extensionLimit);

                while (parentBody != null && parentBody.getValue().isNotBiggerThan(extensionLimit)) {
                    generatedBodies.add(createBody(parentBody));
                    parentBody = parentBody.getNextActiveBody();
                    //log.debug("  added: {}", extensionLimit);
                }
            } else {
                if (!parentBodyProvider.isExtendable()) {
                    parentBodyProvider.deletePcnConnection(this);
                    if (localNode.getSmallestActiveParentNodeConnection().equals(this)) {
                        localNode.setSmallestActiveParentNodeConnection(nextPnc);
                    } else {
                        log.error("THIS SHOULD NOOOOT HAPPEN I RECKON {}", this);
                    }
                }
                /*
                log.debug("NOOOOOOOOOOOOOOOOOOOOOOOOOOOW {}", parentBodyProvider.isExtendable());
                if (!parentBodyProvider.isExtendable()) {
                    log.debug("NOOOOOOOOOOOOOOOOOOOOOOOOOOOW");
                    if (localNode.getSmallestActiveParentNodeConnection().equals(this)) {
                        localNode.setSmallestActiveParentNodeConnection(nextPnc);
                        parentBodyProvider.deletePcnConnection(this);
                    } else {
                        log.error("THIS SHOULD NOOOOT HAPPEN I RECKON {}", this);
                    }
                }

                 */
            }
        }
    }

    public boolean isExtendable() {

        if (limitBody != null) {
            if (limitBody.getParent().getNextActiveBody() == null) {
                if (!parentBodyProvider.isExtendable()) {
                    return false;
                }
            }
            //return parentBodyProvider.isExtendable();
        }
        return true;
    }

    public Body createBody(Body parentBody) {
        limitBody = Body.builder().bodyNode(localNode).parent(parentBody)
                .value(localNode.getValue().multiply(parentBody.getValue()))
                .factor(localNode.getFactor().multiply(parentBody.getFactor())).parentNodeConnection(this).build();
        parentBody.getOffsprings().add(limitBody);
        return limitBody;
    }
}
