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
    private int activeOffspringCounter = 0;
    private Body lastCreatedBody;
    @Builder.Default
    private Integer tempId = null;
    @Builder.Default
    private boolean extendable = true;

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
        Body previousParentBody = lastCreatedBody.getParent();
        while (previousParentBody.getLargerBody() != null && previousParentBody.getLargerBody().getFactor().isNotBiggerThan(parentFactorLimit)) {
            //if (previousParentBody.getBodyNode().getBodyNodeId() >= smallestParentProvider.getBodyNodeId()) {
                factorLimitBodies.add(createBody(lastCreatedBody.getParent().getLargerBody()));
            //}
            previousParentBody = previousParentBody.getLargerBody();
            //log.info(" createBody {}", lastCreatedBody);
        }
        return factorLimitBodies;
    }

    public Body createBody(Body parent) {
        lastCreatedBody = Body.builder().bodyNode(this).parent(parent)
                .value(this.getValue().multiply(parent.getValue()))
                .factor(this.getFactor().multiply(parent.getFactor())).build();
        parent.getOffsprings().add(lastCreatedBody);
        //log.debug(" - CREATED BODY - {}", lastCreatedBody);
        return lastCreatedBody;
    }

    public void increaseActiveOffspringCounter() {
        activeOffspringCounter++;
    }

    public void decreaseActiveOffspringCounter() {
        activeOffspringCounter--;
    }

}
