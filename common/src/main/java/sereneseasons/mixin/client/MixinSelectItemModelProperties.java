/*******************************************************************************
 * Copyright 2024, the Glitchfiend Team.
 * All rights reserved.
 ******************************************************************************/
package sereneseasons.mixin.client;

import net.minecraft.client.renderer.item.properties.select.ContextDimension;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sereneseasons.client.item.ContextCalendarType;

@Mixin(SelectItemModelProperties.class)
public class MixinSelectItemModelProperties
{
    @Inject(method = "bootstrap", at=@At("TAIL"), remap = false)
    private static void onBootstrap(WritableRegistry<SelectItemModelProperty.Type<?, ?>> registry, CallbackInfo ci)
    {
        Registry.register(registry, Identifier.withDefaultNamespace("context_calendar_type"), ContextCalendarType.TYPE);
    }
}
