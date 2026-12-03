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
    @Builder.Default
    private boolean providing = true;

    @Override
    public String toString() {
        return parentBodyProvider + "-" + localNode + " limitBody: " + limitBody + " (" + activeBodyCounter + ")";
    }

    public List<Body> generateBodiesForBodyNode(ScientificNumber factorLimit) {
        List<Body> generatedBodies = new ArrayList<>();

        //log.debug("generateBodiesForBodyNode: localNode: {}, parentBodyProvider: {}, factorLimit: {}", localNode, parentBodyProvider, factorLimit);

        if (limitBody == null) {
            attemptFindLimitBody(factorLimit, generatedBodies);
        }

        generateBodies(factorLimit, generatedBodies);

        if (localNode.getLargeestActiveParentNodeConnection().equals(this)) {
            if(localNode.getNextActiveParentNodeConnection() == null) {
                attemptCreateNextPnc(factorLimit, generatedBodies);
            } else {
                attemptFindLimitBodyForNextPnc(factorLimit, generatedBodies);
            }
            if (nextPnc != null) {
                generatedBodies.addAll(nextPnc.generateBodiesForBodyNode(factorLimit));
            }
        } else {
            generatedBodies.addAll(nextPnc.generateBodiesForBodyNode(factorLimit));
        }

        log.debug("  generatedBodies: {}, limitBody: {}", generatedBodies, limitBody);
        return generatedBodies;
    }

    private void generateBodies(ScientificNumber factorLimit, List<Body> generatedBodies) {
        if (limitBody != null) {
            log.debug("  limitBody: {}", limitBody);
            if (limitBody.getParent().getNextActiveBody() != null) {

                Body parentBody = limitBody.getParent().getNextActiveBody();
                ScientificNumber extensionLimit = factorLimit.divide(localNode.getFactor());
                log.debug("  extensionLimit: {}", extensionLimit);
                while (parentBody != null && parentBody.getFactor().isNotBiggerThan(extensionLimit)) {
                    limitBody.setLargerBody(localNode.createBody(parentBody, this));
                    limitBody = limitBody.getLargerBody();
                    generatedBodies.add(limitBody);
                    log.debug("  ADDED limitBody: {}", limitBody);
                    parentBody = parentBody.getNextActiveBody();
                }
            }
        }
    }

    private void attemptFindLimitBodyForNextPnc(ScientificNumber factorLimit, List<Body> generatedBodies) {
        //log.debug("  attempt next pnc limitBody find for: {}", localNode.getNextActiveParentNodeConnection().parentBodyProvider);
        if (localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody() != null){
            ScientificNumber joiningFactor = localNode.getNextActiveParentNodeConnection().parentBodyProvider.getSmallestActiveBody().getFactor()
                    .multiply(localNode.getFactor());
            //log.debug("  attempt next pnc joiningFactor: {}", joiningFactor);
            if (joiningFactor.isNotBiggerThan(factorLimit)) {
                nextPnc = localNode.getNextActiveParentNodeConnection();
                localNode.setNextActiveParentNodeConnection(null);
                nextPnc.setLimitBody(localNode.createBody(nextPnc.parentBodyProvider.getSmallestActiveBody(), nextPnc));
                localNode.setLargeestActiveParentNodeConnection(nextPnc);
                generatedBodies.add(nextPnc.limitBody);
                //log.debug("  ADDED joiningBody: {}", nextPnc.limitBody);
            }
        }
    }

    private void attemptCreateNextPnc(ScientificNumber factorLimit, List<Body> generatedBodies) {
        //log.debug("  attempt next pnc: {}", parentBodyProvider.getLargerBodyNode());
        if (parentBodyProvider.getLargerBodyNode() != null) {
            localNode.setNextActiveParentNodeConnection(ParentNodeConnection.builder().localNode(localNode).parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build());
                //nextPnc = ParentNodeConnection.builder().localNode(localNode).parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build();
                //localNode.setLargeestActiveParentNodeConnection(nextPnc);
                //log.debug("  attempt next pnc getSmallestActiveBody: {}", parentBodyProvider.getLargerBodyNode().getSmallestActiveBody());
            //if (!parentBodyProvider.getLargerBodyNode().equals(parentBodyProvider.getParentNode().getNextBodyNode())) {
                attemptFindLimitBodyForNextPnc(factorLimit, generatedBodies);
            //}
        }
    }

    private void attemptFindLimitBody(ScientificNumber factorLimit, List<Body> generatedBodies) {
        //log.debug("  attempt pnc limitBody find for: {}", parentBodyProvider);
        if (parentBodyProvider.getSmallestActiveBody() != null){
            ScientificNumber joiningFactor = parentBodyProvider.getSmallestActiveBody().getFactor().multiply(localNode.getFactor());
            //log.debug("  attempt pnc joiningFactor: {}", joiningFactor);
            if (joiningFactor.isNotBiggerThan(factorLimit)) {
                limitBody = localNode.createBody(parentBodyProvider.getSmallestActiveBody(), this);
                //log.debug("  ADDED joiningBody: {}", limitBody);
                generatedBodies.add(limitBody);
            }
        }
    }

    public boolean isExtendable() {

        if (limitBody != null) {
            return parentBodyProvider.isExtendable();
        }
        return true;
    }

    public void increaseActiveBodyCounter() {
        activeBodyCounter++;
    }

    public void decreaseActiveBodyCounter() {
        activeBodyCounter--;
    }
}
