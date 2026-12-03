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
    private int activeBodyCounter = 0;

    public List<Body> generateBodiesForBodyNode(ScientificNumber factorLimit) {
        List<Body> generatedBodies = new ArrayList<>();

        //log.debug("generateBodiesForBodyNode: localNode: {}, parentBodyProvider: {}, limitBody: {}", localNode, parentBodyProvider, limitBody);
        //log.debug("  getNextActiveBody: {}", limitBody.getParent().getNextActiveBody());

        if (limitBody == null) {
            prevPnc.attemptFindLimitBodyForNextPnc(factorLimit, generatedBodies);
        }

        if (limitBody != null) {
            if (limitBody.getParent().getNextActiveBody() != null) {

                Body parentBody = limitBody.getParent().getNextActiveBody();
                ScientificNumber extensionLimit = factorLimit.divide(localNode.getFactor());
                while (parentBody != null && parentBody.getFactor().isNotBiggerThan(extensionLimit)) {
                    limitBody.setLargerBody(localNode.createBody(parentBody, this));
                    limitBody = limitBody.getLargerBody();
                    generatedBodies.add(limitBody);
                    parentBody = parentBody.getNextActiveBody();
                }
            }
        }

        if (nextPnc == null) {
            attemptCreateNextPnc(factorLimit, generatedBodies);
        } else if (nextPnc.limitBody == null) {
            attemptFindLimitBodyForNextPnc(factorLimit, generatedBodies);
        }

        if (limitBody != null && limitBody.getNextActiveBody() == null) {
            localNode.setSmallestActiveParentNodeConnection(nextPnc);
        }

        if (nextPnc != null && nextPnc.limitBody != null) {
            generatedBodies.addAll(nextPnc.generateBodiesForBodyNode(factorLimit));
        }
        return generatedBodies;
    }

    private void attemptFindLimitBodyForNextPnc(ScientificNumber factorLimit, List<Body> generatedBodies) {
        if (nextPnc.getParentBodyProvider().getSmallestActiveBody() != null){
            ScientificNumber joiningFactor = parentBodyProvider.getLargerBodyNode().getSmallestActiveBody().getFactor()
                    .multiply(localNode.getFactor());
            //log.debug("  attempt nexz pnc joiningFactor: {}", joiningFactor);
            if (joiningFactor.isNotBiggerThan(factorLimit)) {
                //nextPnc = ParentNodeConnection.builder().localNode(localNode).parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build();
                nextPnc.setLimitBody(localNode.createBody(nextPnc.parentBodyProvider.getSmallestActiveBody(), nextPnc));
                generatedBodies.add(nextPnc.limitBody);
            }
        }
    }

    private void attemptCreateNextPnc(ScientificNumber factorLimit, List<Body> generatedBodies) {
        //log.debug("  attempt nexz pnc: {}", parentBodyProvider.getLargerBodyNode());
        if (parentBodyProvider.getLargerBodyNode() != null) {
            nextPnc = ParentNodeConnection.builder().localNode(localNode).parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build();
            localNode.setLargeestActiveParentNodeConnection(nextPnc);
            //log.debug("  attempt nexz pnc getSmallestActiveBody: {}", parentBodyProvider.getLargerBodyNode().getSmallestActiveBody());
            attemptFindLimitBodyForNextPnc(factorLimit, generatedBodies);
        }
    }

    public boolean isExtendableRecursive() {

        //log.info("isExtendable: {} limitBody: {}",localNode, limitBody);
        if (limitBody == null) {
            return true;
        }

        if (nextPnc != null) {
            if (nextPnc.limitBody == null) {
                //log.info("isExtendable: {} nextPnc.limitBody: {}",localNode, nextPnc.limitBody);
                return true;
            } else {
                //log.info("isExtendable: return parent boolean");
                return nextPnc.isExtendableRecursive();
            }
        } else {
            return false;
        }
    }

    public boolean isExtendable() {
        /*
        if (limitBody != null) {
            if (limitBody.getParent().getNextActiveBody() == null) {
                if (limitBody.getParent().getBodyNode().getBodyNodeId() < limitBody.getParent().getBodyNode().getParentNode().getNextBodyNode().getBodyNodeId()) {
                    return false;
                }
            }
        }
        return true;

         */

        return parentBodyProvider.isExtendable();
    }

    public void increaseActiveBodyCounter() {
        activeBodyCounter++;
    }

    public void decreaseActiveBodyCounter() {
        activeBodyCounter--;
    }
}
