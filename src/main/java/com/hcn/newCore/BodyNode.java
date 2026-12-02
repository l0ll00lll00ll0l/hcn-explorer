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
    //TODO move these properties to PNC
    private Body smallestActiveBody;
    private Body largestActiveBody;

    @Override
    public String toString() {
        if (parentNode instanceof ApiNode) {return "p" + parentNode.getFirstPrime().getIndex() + "^" + bodyNodeId;}
        else {return "t" + bodyNodeId;}
    }

    public List<Body> generateBodies(ScientificNumber factorLimit) {

        //log.debug(" BodyNode - generateBodies factorLimit: {} - factor: {}", factorLimit, factor);
        List<Body> factorLimitBodies = new ArrayList<>();
        ScientificNumber parentFactorLimit = factorLimit.divide(factor);
        //log.info(" generateBodies: parentFactorLimit = {}", parentFactorLimit);
        //log.info(" generateBodies: lastParentProvider.getLargerBody() = {}", lastCreatedBody.getParent().getLargerBody());
        //log.debug(" getFactor {}", lastCreatedBody.getParent().getLargerBody().getFactor());
        return smallestActiveParentNodeConnection.generateBodiesForBodyNode(factorLimit);
        /*
        Body previousParentBody = lastCreatedBody.getParent();
        while (previousParentBody.getLargerBody() != null && previousParentBody.getLargerBody().getFactor().isNotBiggerThan(parentFactorLimit)) {
            if (parentNode.isBodySuitableForBodyNode(previousParentBody.getLargerBody(), this)) {
                factorLimitBodies.add(createBody(previousParentBody.getLargerBody()));
            }
                //log.debug("NOT Suitable {} {}", parentNode, this);
           // }
            previousParentBody = previousParentBody.getLargerBody();
            //log.info(" createBody {}", lastCreatedBody);
        }
        return factorLimitBodies;

         */
    }

    public Body createBody(Body parent) {
        Body lastCreatedBody = Body.builder().bodyNode(this).parent(parent)
                .value(this.getValue().multiply(parent.getValue()))
                .factor(this.getFactor().multiply(parent.getFactor())).build();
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
        if (smallestActiveParentNodeConnection == null) {
            return true;
        }
        if (!smallestActiveParentNodeConnection.isExtendable()) {
            if (largeestActiveParentNodeConnection == null){
                return true;
            } else {
                if (largeestActiveParentNodeConnection.getParentBodyProvider().getSmallestActiveBody() == null) {
                    return false;
                } else {
                    return true;
                }
            }
        } else {
            return true;
        }
    }
}
