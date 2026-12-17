package content.block.custom;

import arc.Events;
import arc.math.Mathf;
import arc.util.Nullable;
import mindustry.content.Fx;
import mindustry.content.Liquids;
import mindustry.game.EventType;
import mindustry.graphics.Pal;
import mindustry.type.LiquidStack;
import mindustry.ui.Bar;
import mindustry.world.blocks.heat.HeatBlock;
import mindustry.world.blocks.power.NuclearReactor;
import mindustry.world.draw.DrawDefault;
import mindustry.world.draw.DrawHeatOutput;
import mindustry.world.draw.DrawMulti;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;
import mindustry.world.meta.StatValues;

public class HeatNuclearReactor extends NuclearReactor {

    @Nullable
    public LiquidStack outputLiquid;
    public boolean explodeOnFull;
    public float heatOutputMult = 10f;

    public HeatNuclearReactor(String name) {
        super(name);
    }

    @Override
    public void setBars() {
        if (this.outputLiquid != null) {
            this.addLiquidBar(this.outputLiquid.liquid);
        }
        addBar("heat", (NuclearReactorBuild entity) -> new Bar("bar.heat", Pal.lightOrange, () -> entity.heat));
    }

    @Override
    public void init() {
        super.init();
        if (this.outputLiquid != null) {
            this.outputsLiquid = true;
            this.hasLiquids = true;
        }

        if (this.explodeOnFull && this.outputLiquid != null && this.explosionPuddleLiquid == null) {
            this.explosionPuddleLiquid = this.outputLiquid.liquid;
        }
    }

    @Override
    public void setStats() {
        super.setStats();
        if (this.outputLiquid != null) {
            this.stats.add(Stat.output, StatValues.liquid(this.outputLiquid.liquid, this.outputLiquid.amount, true));
        }
        this.stats.add(Stat.output, heatOutput, StatUnit.heatUnits);
    }

    public class HeatNuclearReactorBuild extends NuclearReactor.NuclearReactorBuild implements HeatBlock {

        public HeatNuclearReactorBuild(){
            super();
        }

        @Override
        public void updateTile() {
            int fuel = this.items.get(HeatNuclearReactor.this.fuelItem);
            float fullness = (float)fuel / (float) HeatNuclearReactor.this.itemCapacity;
            this.productionEfficiency = fullness;
            if (fuel > 0 && this.enabled) {
                this.heat += (fullness * HeatNuclearReactor.this.heating * Math.min(this.delta(), 4.0F)) / (float) (Math.min(1, Math.max(0.75, 1 - heat)));
                if (this.timer(HeatNuclearReactor.this.timerFuel, (float) (HeatNuclearReactor.this.itemDuration * Math.min(1, Math.max(0.10, 1 - productionEfficiency * 2 - heat)) / this.timeScale))) {
                    this.consume();
                }
            } else {
                this.productionEfficiency = 0.0F;
            }

            //MODIFIED
            if (this.heat > 0.0F) {
                this.heat -= (float) Math.max(0.004, Math.min(0.007, (0.95 - this.heat) * (0.95 - this.heat)));
            }
            if (this.heat <= 0 && fuel == 0){
                this.heat = 0;
            }

            if (this.heat > HeatNuclearReactor.this.smokeThreshold) {
                float smoke = 1.0F + (this.heat - HeatNuclearReactor.this.smokeThreshold) / (1.0F - HeatNuclearReactor.this.smokeThreshold);
                if (Mathf.chance((double)smoke / (double)20.0F * (double)this.delta())) {
                    Fx.reactorsmoke.at(this.x + Mathf.range((float)(HeatNuclearReactor.this.size * 8) / 2.0F), this.y + Mathf.range((float)(HeatNuclearReactor.this.size * 8) / 2.0F));
                }
            }

            this.heat = Mathf.clamp(this.heat);
            if (this.heat >= 0.999F) {
                Events.fire(new EventType.GeneratorPressureExplodeEvent(this));
                this.kill();
            }

            //ADDED
            if (HeatNuclearReactor.this.outputLiquid != null) {
                float added = Math.min(this.productionEfficiency * this.delta() * HeatNuclearReactor.this.outputLiquid.amount, HeatNuclearReactor.this.liquidCapacity - this.liquids.get(HeatNuclearReactor.this.outputLiquid.liquid));
                this.liquids.add(HeatNuclearReactor.this.outputLiquid.liquid, added);
                this.dumpLiquid(HeatNuclearReactor.this.outputLiquid.liquid);
                if (HeatNuclearReactor.this.explodeOnFull && this.liquids.get(HeatNuclearReactor.this.outputLiquid.liquid) >= HeatNuclearReactor.this.liquidCapacity - 0.01F) {
                    this.kill();
                    Events.fire(EventType.Trigger.thoriumReactorOverheat);
                }
            }
        }

        @Override
        public float heat() {
            return heat * heatOutputMult;
        }

        @Override
        public float heatFrac(){
            return heat;
        }
    }
}
