package com.htdg9000.ironmod.item;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/** Pieza del traje desplegado. No tiene durabilidad: el desgaste lo lleva el traje entero. */
public class SuitPieceItem extends ArmorItem {
    public SuitPieceItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }
}
