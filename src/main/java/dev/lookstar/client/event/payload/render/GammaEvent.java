package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

 
public class GammaEvent extends LookStarEvent {
    private double gammaValue;

    public GammaEvent(double gammaValue) {
        this.gammaValue = gammaValue;
    }

    public double getGammaValue() {
        return this.gammaValue;
    }

    public void setGammaValue(final double gammaValue) {
        this.gammaValue = gammaValue;
    }
}
