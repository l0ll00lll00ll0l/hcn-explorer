package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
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
    private int activeBodyCounter = 0;
    @Builder.Default
    private boolean providing = true;

    @Override
    public String toString() {
        return parentBodyProvider + "-" + localNode + " limitBody: " + limitBody + " (" + activeBodyCounter + ")";
    }

    public void attemptNextPnc(ScientificNumber factorLimit, List<Body> generatedBodies) {
        if (localNode.getNextActiveParentNodeConnection() == null) {
            //log.debug("create nextPnc, parentBodyProvider.getLargerBodyNode(): {}", parentBodyProvider.getLargerBodyNode());
            if (parentBodyProvider.getLargerBodyNode() != null) {
                localNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(localNode)
                        .parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build());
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
                ScientificNumber joiningFactor = localNode.getNextActiveParentNodeConnection().joiningParentBody.getFactor().multiply(localNode.getFactor());
                //log.debug("  joiningFactor: {} factorLimit: {}", joiningFactor, factorLimit);
                if (joiningFactor.isNotBiggerThan(factorLimit)) {
                    nextPnc = localNode.getNextActiveParentNodeConnection();
                    localNode.setNextActiveParentNodeConnection(null);
                    nextPnc.createBody(nextPnc.parentBodyProvider.getSmallestActiveBody());
                    localNode.setLargeestActiveParentNodeConnection(nextPnc);
                    generatedBodies.add(nextPnc.limitBody);
                    //log.debug("  created body: {}", nextPnc.limitBody);
                    nextPnc.attemptNextPnc(factorLimit, generatedBodies);
                }
            }
        }
    }

    public void generateBodies(ScientificNumber factorLimit, List<Body> generatedBodies) {
        if (limitBody != null) {
            //log.debug("  limitBody: {}", limitBody);
            if (limitBody.getParent().getNextActiveBody() != null) {

                Body parentBody = limitBody.getParent().getNextActiveBody();
                ScientificNumber extensionLimit = factorLimit.divide(localNode.getFactor());
                //log.debug("  extensionLimit: {}", extensionLimit);

                while (parentBody != null && parentBody.getFactor().isNotBiggerThan(extensionLimit)) {
                    generatedBodies.add(createBody(parentBody));
                    parentBody = parentBody.getNextActiveBody();
                }
            }
        }
    }

    public boolean isExtendable() {

        if (limitBody != null) {
            if (limitBody.getParent().getNextActiveBody() == null) {
                if (!parentBodyProvider.isNextPncAllowed()) {
                    return false;
                }
            }
            //return parentBodyProvider.isExtendable();
        }
        return true;
    }

    public void increaseActiveBodyCounter() {
        activeBodyCounter++;
    }

    public void decreaseActiveBodyCounter() {
        activeBodyCounter--;
    }

    public Body createBody(Body parentBody) {
        limitBody = Body.builder().bodyNode(localNode).parent(parentBody)
                .value(localNode.getValue().multiply(parentBody.getValue()))
                .factor(localNode.getFactor().multiply(parentBody.getFactor())).parentNodeConnection(this).build();
        parentBody.getOffsprings().add(limitBody);
        return limitBody;
    }
}
