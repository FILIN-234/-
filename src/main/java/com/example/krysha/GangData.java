package com.example.krysha;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Запоминает постройки, для которых шанс банды уже разыгран. */
public class GangData extends SavedData {
    private final LongOpenHashSet checked = new LongOpenHashSet();

    public static GangData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(GangData::load, GangData::new, "krysha_gangs");
    }

    private static GangData load(CompoundTag tag) {
        GangData data = new GangData();
        for (long key : tag.getLongArray("Checked")) {
            data.checked.add(key);
        }
        return data;
    }

    public boolean isChecked(long key) {
        return checked.contains(key);
    }

    public void markChecked(long key) {
        checked.add(key);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("Checked", checked.toLongArray());
        return tag;
    }
}
