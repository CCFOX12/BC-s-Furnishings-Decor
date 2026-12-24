package cc.fox.bcsfurnishings.client.trim;

import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.trim.ArmorTrim;

public record ExtraTrimKey(
		ArmorTrim trim,
		EquipmentClientInfo.LayerType layerType,
		ResourceKey<EquipmentAsset> equipmentAsset
) {
}
