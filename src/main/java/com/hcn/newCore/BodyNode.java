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
public class BodyNode {

    private MatrixNode parentNode;
    private int bodyNodeId;
    private BodyNode smallerBodyNode;
    private BodyNode largerBodyNode;
    private ScientificNumber value;
    private ScientificNumber factor;
    @Builder.Default
    private Integer tempId = null;
    private final List<Body> discardedOffsprings = new ArrayList<>();
    @Builder.Default
    private ParentNodeConnection smallestActiveParentNodeConnection = null;
    @Builder.Default
    private ParentNodeConnection largeestActiveParentNodeConnection = null;
    private Body smallestActiveBody;
    private Body largestActiveBody;

    @Override
    public String toString() {
        if (parentNode instanceof ApiNode) {return "p" + parentNode.getFirstPrime().getIndex() + "^" + bodyNodeId;}
        else {return "t" + bodyNodeId;}
    }

    public Body createBody(Body parent, ParentNodeConnection parentNodeConnection) {
        Body lastCreatedBody = Body.builder().bodyNode(this).parent(parent)
                .value(this.getValue().multiply(parent.getValue()))
                .factor(this.getFactor().multiply(parent.getFactor())).parentNodeConnection(parentNodeConnection).build();
        parent.getOffsprings().add(lastCreatedBody);
        //log.debug(" - CREATED BODY - {}", lastCreatedBody);
        return lastCreatedBody;
    }

    public int getActiveOffspringCounter() {
        Body walker = smallestActiveBody;
        int counter = 0;
        while (walker != null) {
            counter++;
            walker = walker.getNextActiveBody();
        }
        return counter;
    }

    public boolean isExtendable() {
        log.debug("");
        log.debug("isExtendable: {}", this);
        if (smallestActiveParentNodeConnection == null) {
            if (parentNode.nextBodyNode.equals(this)) {
                log.debug("  isExtendable: smallestActiveParentNodeConnection is null, nextBodyNode TRUE");
                return true;
            } else {
                log.debug("  isExtendable: smallestActiveParentNodeConnection is null, not nextBodyNode FALSE");
                return false;
            }
        }

        if (!smallestActiveParentNodeConnection.isExtendableRecursive()) {
            if (largeestActiveParentNodeConnection == null){
                log.debug("  isExtendable: largeestActiveParentNodeConnection is null, TRUE");
                return true;
            } else {
                if (largeestActiveParentNodeConnection.getParentBodyProvider().getSmallestActiveBody() == null) {
                    log.debug("  isExtendable: No active body, FALSE");
                    return false;
                } else {
                    log.debug("  isExtendable: Yes active body, TRUE");
                    return true;
                }
            }
        } else {
            log.debug("  isExtendable: None, TRUE");
            return true;
        }
    }
}
