package com.acentury1800s;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Ponto de entrada do mod A Century of the 1800s.
 */
@Mod(ACentury1800s.MOD_ID)
public final class ACentury1800s {
    public static final String MOD_ID = "acentury1800s";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ACentury1800s() {
        LOGGER.info("A Century of the 1800s carregado.");
    }
}
