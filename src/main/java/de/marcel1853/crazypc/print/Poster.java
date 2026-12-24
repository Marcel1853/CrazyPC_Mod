package de.marcel1853.crazypc.print;

import de.marcel1853.crazypc.core.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** Ausdruck, der ohne Rahmen an der Wand klebt. Ein Schlag nimmt ihn ab, ein Rechtsklick dreht ihn. */
public class Poster extends ItemFrame {
    public Poster(EntityType<? extends Poster> type, Level level) {
        super(type, level);
        setInvisible(true);   // der Rahmen selbst wird nicht gezeichnet
    }

    Poster(Level level, BlockPos pos, Direction side, ItemStack print) {
        super(ModEntities.POSTER.get(), level, pos, side);
        setInvisible(true);
        setItem(print, false);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isInvulnerableToBase(source) || isRemoved()) return false;
        if (source.getEntity() instanceof Mob && !level.getGameRules().get(GameRules.MOB_GRIEFING)) return false;
        kill(level, source.getEntity());
        markHurt();
        dropItem(level, source.getEntity());
        return true;
    }

    @Override
    public void dropItem(ServerLevel level, @Nullable Entity causedBy) {
        playSound(getBreakSound(), 1, 1);
        if (!level.getGameRules().get(GameRules.ENTITY_DROPS) || causedBy instanceof Player p && p.hasInfiniteMaterials()) return;
        if (!getItem().isEmpty()) spawnAtLocation(level, getItem().copy());
    }

    @Override
    public SoundEvent getAddItemSound() {
        return SoundEvents.PAINTING_PLACE;
    }

    @Override
    public SoundEvent getPlaceSound() {
        return SoundEvents.PAINTING_PLACE;
    }

    @Override
    public SoundEvent getBreakSound() {
        return SoundEvents.PAINTING_BREAK;
    }

    @Override
    protected ItemStack getFrameItemStack() {
        return getItem().copy();
    }
}
