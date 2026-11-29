package legacyconnector.v1_20_1.net.minecraftforge.common;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;

/** Legacy marker contract retained for enums compiled against Forge 1.20.1. */
public interface IExtensibleEnum {
    @Deprecated
    default void init() {}

    static <E extends Enum<E> & StringRepresentable> Codec<E> createCodecForExtensibleEnum(
            Supplier<E[]> valuesSupplier, Function<? super String, ? extends E> enumValueFromNameFunction) {
        return Codec.either(Codec.STRING, Codec.INT).comapFlatMap(
                either -> either.map(
                        name -> {
                            E value = enumValueFromNameFunction.apply(name);
                            return value == null
                                    ? DataResult.error(() -> "Unknown enum value name: " + name)
                                    : DataResult.success(value);
                        },
                        ordinal -> {
                            E[] values = valuesSupplier.get();
                            return ordinal >= 0 && ordinal < values.length
                                    ? DataResult.success(values[ordinal])
                                    : DataResult.error(() -> "Unknown enum id: " + ordinal);
                        }),
                value -> Either.left(value.getSerializedName()));
    }
}
