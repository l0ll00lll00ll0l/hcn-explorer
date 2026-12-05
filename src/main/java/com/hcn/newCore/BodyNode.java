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
    @Builder.Default
    private ParentNodeConnection nextActiveParentNodeConnection = null;
    @Builder.Default
    private Body joiningParentBody = null;
    private Body smallestActiveBody;
    private Body largestActiveBody;

    @Override
    public String toString() {
        if (parentNode instanceof ApiNode) {return "p" + parentNode.getFirstPrime().getIndex() + "^" + bodyNodeId;}
        else {return "t" + bodyNodeId;}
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

        if (parentNode.getPrevMatrixNode() == null) {
            return false;
        }
        if (isNextPncAllowed()) {
            return true;
        }

        ParentNodeConnection walker = largeestActiveParentNodeConnection;
        while (walker != null) {
            if (walker.isExtendable()) {
                return true;
            }
            walker = walker.getPrevPnc();
        }
        return false;
    }

    public boolean isNextPncAllowed() {
        if (largeestActiveParentNodeConnection != null && largeestActiveParentNodeConnection.getActiveBodyCounter() > 0) {
            return true;
        }
        return false;
    }
}
