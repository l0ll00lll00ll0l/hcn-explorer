package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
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
    private final List<ParentNodeConnection> offSpringPncs = new ArrayList<>();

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

    public boolean isExtendableFromBottom() {

        //log.debug("isExtendableFromBottom: {}", this);
        if (parentNode.getPrevMatrixNode() == null) {
            //log.debug("isExtendableFromBottom: {} Next MatrixNode is NULL");
            return false;
        }

        if (isNextPncAllowed()) {
            //log.debug("true: largest PNC has at least 1 activeBody");
            return true;
        }

        ParentNodeConnection walker = largeestActiveParentNodeConnection;
        //log.debug("walker: {}", walker);
        while (walker != null) {
            if (walker.isExtendable()) {
                //log.debug("true: walker.isExtendable()");
                return true;
            }
            walker = walker.getPrevPnc();
        }
        return false;
    }

    public boolean isExtendable() {

        if (parentNode.getPrevMatrixNode() == null) {
            log.debug("isExtendable false: Next MatrixNode is NULL");
            return false;
        }

        if (parentNode.getLargestActiveBodyNode().equals(this)) {
            log.debug("isExtendable true: largestActive BodyNode");
            return true;
        }

        BodyNode smallestExtendableBodyNode = parentNode.getSmallestExtendableBodyNode();
        if (smallestExtendableBodyNode != null) {
            log.debug("smallestExtendableBodyNode: {}", smallestExtendableBodyNode);
            if (smallestExtendableBodyNode.getBodyNodeId() <= bodyNodeId) {
                log.debug("isExtendable true: smallestExtendableBodyNode: {} <= this: {}", smallestExtendableBodyNode.getBodyNodeId(), bodyNodeId);
                return true;
            }
        }

        return false;
    }

    public boolean isNextPncAllowed() {
        if (parentNode.getPrevMatrixNode() == null) {
            return false;
        }

        if (parentNode.getSmallestActiveBodyNode().bodyNodeId > bodyNodeId) {
            return false;
        }

        ParentNodeConnection smallestPcnWithActiveBody = getSmallestPcnWithActiveBody();
        if (smallestPcnWithActiveBody != null) {
            if (largeestActiveParentNodeConnection != null && largeestActiveParentNodeConnection.isHasActiveOffspring()) {
                return true;
            } else {
                return false;
            }
        } else {
            return true;
        }
    }

    public List<Body> generateBodiesForBodyNode(ScientificNumber valueLimit) {
        List<Body> generatedBodies = new ArrayList<>();
        log.debug("generateBodiesForBodyNode {}, largeestActiveParentNodeConnection.getActiveBodyCounter(): {}", this, largeestActiveParentNodeConnection.isHasActiveOffspring());
        if (isNextPncAllowed()) {
            log.debug("generatedBodies BEFORE {}", generatedBodies);
            largeestActiveParentNodeConnection.attemptNextPnc(valueLimit, generatedBodies);
            log.debug("generatedBodies AFTER {}", generatedBodies);
        }

        ParentNodeConnection pnc = smallestActiveParentNodeConnection;
        while (pnc != null && pnc.getLimitBody() != null) {
            log.debug("generateBodies pnc: {}", pnc);
            pnc.generateBodies(valueLimit, generatedBodies);
            pnc = pnc.getNextPnc();
        }

        log.debug("generatedBodies AFTER {}", generatedBodies);
        return generatedBodies;
    }

    private ParentNodeConnection getSmallestPcnWithActiveBody() {
        ParentNodeConnection walker = smallestActiveParentNodeConnection;
        while (walker != null) {
            if (walker.isHasActiveOffspring()) {
                return walker;
            }
            walker = walker.getNextPnc();
        }
        return null;
    }

    public List<ParentNodeConnection> GUIgetActivePncs() {
        List<ParentNodeConnection> activePncs = new ArrayList<>();
        if (smallestActiveParentNodeConnection == null) {
            return activePncs;
        }
        ParentNodeConnection walker = smallestActiveParentNodeConnection;
        while (walker != null) {
            activePncs.add(walker);
            if (walker == largeestActiveParentNodeConnection) break;
            walker = walker.getNextPnc();
        }
        return activePncs;
    }

    public List<Body> GUIgetActiveBodies(){
        List<Body> activeBodies = new ArrayList<>();
        Body walker = smallestActiveBody;
        while (walker != null) {
            activeBodies.add(walker);
            walker = walker.getNextActiveBody();
        }
        return activeBodies;
    }

    public ScientificNumber calculateJoiningValue() {
        return  joiningParentBody.getValue().multiply(value);
    }

    public void deletePcnConnection(ParentNodeConnection parentNodeConnection) {
        offSpringPncs.remove(parentNodeConnection);
        if (offSpringPncs.isEmpty() && parentNode.getSmallestActiveBodyNode().equals(this)) {
            parentNode.setSmallestActiveBodyNode(largerBodyNode);
        }
    }
}
