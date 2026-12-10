package com.veteam.voluminousenergy.setup;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.items.VEBlockItems;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.util.TextUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.ArrayList;
import java.util.List;

public class VESetup {

    public static void registerCreativeTabs(RegisterEvent event) {
        boolean searchbar = true;

        event.register(Registries.CREATIVE_MODE_TAB, registerer -> registerer.register(
                ResourceKey.create(
                        Registries.CREATIVE_MODE_TAB,
                        Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, "voluminous_energy_cumulative_tab")
                ),
                CreativeModeTab.builder()
                        .icon(() -> new ItemStack(VEFluids.RFNA_BUCKET_REG.get()))
                        .title(TextUtil.translateString("tab.voluminousenergy.voluminousenergy"))
                        .displayItems((featureFlags, output) -> {
                            ArrayList<ItemStack> creativeTabStacks = new ArrayList<>();

                            // Machine & block items
                            creativeTabStacks.addAll(assembleItemsFromDeferredRegistry(VEBlockItems.VE_BLOCK_ITEM_REGISTRY));

                            // Item items
                            creativeTabStacks.addAll(assembleItemsFromDeferredRegistry(VEItems.VE_ITEM_REGISTRY));

                            output.acceptAll(creativeTabStacks);
                        })
                        //.hideTitle()
                        //.withSearchBar(12)
                        .build()
        ));

    }
    
    private static List<ItemStack> assembleItemsFromDeferredRegistry(DeferredRegister<Item> deferredRegister) {
        ArrayList<ItemStack> stackStore = new ArrayList<>();

        for (DeferredHolder<Item,? extends Item> itemRegistryObject : deferredRegister.getEntries()) {
            Item item = itemRegistryObject.get();
            stackStore.add(new ItemStack(item));
            //TODO FIX ME
//            if (item instanceof VEEnergyItem) {
//                ItemStack unchargedStack = new ItemStack(item);
//                ItemStack chargedStack = new ItemStack(item);
//
//                IEnergyStorage storage = chargedStack.getCapability(Capabilities.EnergyStorage.ITEM);
//                storage.receiveEnergy(storage.getMaxEnergyStored(),false);
//
//                List<ItemStack> energyItemCollection = List.of(unchargedStack, chargedStack);
//                stackStore.addAll(energyItemCollection);
//            } else {
//                stackStore.add(new ItemStack(item));
//            }
        }

        return stackStore;
    }

    public void init() {
    }

}
