package noppes.npcs.ai.movement;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.constants.AnimationKind;
import noppes.npcs.entity.EntityNPCInterface;

public class EntityAINpcPanic extends Goal {

   private static final int MaxPanicTicks = 200; // 防止寻路卡住时一直占着移动标记
   private final EntityNPCInterface npc;
   private final float speed;
   private double randPosX;
   private double randPosY;
   private double randPosZ;
   private int panicTicks;

   public EntityAINpcPanic(EntityNPCInterface npcIn, float runSpeed) {
      npc = npcIn;
      speed = runSpeed;
      setFlags(EnumSet.of(Flag.MOVE));
   }

   @Override
   public boolean canUse() {
      if ((npc.getTarget() != null || npc.isOnFire()) &&
              (!CustomNpcs.ShowCustomAnimation ||
                      !npc.animation.isAnimated(AnimationKind.ATTACKING, AnimationKind.INIT, AnimationKind.INTERACT, AnimationKind.DIES))) {
         Vec3 vec = DefaultRandomPos.getPos(npc, 5, 4);
         if (vec != null) {
            randPosX = vec.x;
            randPosY = vec.y;
            randPosZ = vec.z;
            return true;
         }
      }
      return false;
   }

   @Override
   public void start() {
      panicTicks = 0;
      npc.getNavigation().moveTo(randPosX, randPosY, randPosZ, speed);
   }

   @Override
   public void tick() { ++panicTicks; }

   @Override
   public boolean canContinueToUse() {
      // 到达或超时后结束 威胁仍在时下一 tick 会重新选点继续逃
      return panicTicks < MaxPanicTicks && !npc.getNavigation().isDone() &&
              (npc.getTarget() != null || npc.isOnFire());
   }

}
