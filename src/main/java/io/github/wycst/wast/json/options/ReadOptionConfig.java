package io.github.wycst.wast.json.options;

public final class ReadOptionConfig {

    // Default configuration
    public final static ReadOptionConfig DEFAULT = new ReadOptionConfig(0);

    // ReadOptionConfig cache
    static ReadOptionConfig[] OPTIONS = new ReadOptionConfig[64];
    static {
        for (int i = 0; i < OPTIONS.length; i++) {
            OPTIONS[i] = new ReadOptionConfig(i);
        }
    }

    // Lax syntax configuration (allowLastEndComma, allowSingleQuotes, allowUnquotedFieldNames)
    public final static ReadOptionConfig LAX_ALE_ASQ_AUFN = new ReadOptionConfig(
            ReadOption.AllowLastEndComma.value |
                    ReadOption.AllowSingleQuotes.value |
                    ReadOption.AllowUnquotedFieldNames.value
    );

    /**
     * Option mask
     */
    public final int mask;

    /**
     * Allow comments
     */
    public final boolean allowComment;

    /**
     * Allow key fields to use single quotes
     */
    public final boolean allowSingleQuotes;

    /**
     * Allow key fields without double quotes
     */
    public final boolean allowUnquotedFieldNames;

    /**
     * Whether to allow a comma after the last element of object properties or collection elements (non‑JSON standard format)
     */
    public final boolean allowLastEndComma;

    /**
     * Use BigDecimal as default number parsing
     */
    public final boolean useBigDecimalAsDefault;

    /**
     * Whether to parse unknown enum types as null
     */
    public final boolean unknownEnumAsNull;

    /**
     * Enable default field instance when interface or abstract class cannot be instantiated
     */
    public final boolean useDefaultFieldInstance;

    /**
     * Disable cache key
     */
    public final boolean disableCacheMapKey;
    /**
     * Convert from hex string to byte array
     */
    public final boolean byteArrayFromHexString;

    public final boolean unMatchedEmptyAsNull;
    public final boolean strictMode;
    public final boolean compatibleMode;

    public static ReadOptionConfig of(ReadOption... readOptions) {
        return readOptions.length == 0 ? DEFAULT : of(ReadOption.masks(readOptions));
    }

    static ReadOptionConfig of(int mask) {
        return mask < OPTIONS.length ? OPTIONS[mask] : new ReadOptionConfig(mask);
    }

    /**
     * Remove specified options and return a new ReadOptionConfig instance
     *
     * @param readOptions options to remove
     * @return ReadOptionConfig instance
     */
    public ReadOptionConfig remove(ReadOption... readOptions) {
        return new ReadOptionConfig(mask & ~ReadOption.masks(readOptions));
    }

    /**
     * Merge specified options and return a new ReadOptionConfig instance
     *
     * @param options options to merge
     * @return ReadOptionConfig instance
     */
    public ReadOptionConfig merge(ReadOption... options) {
        return new ReadOptionConfig(mask | ReadOption.masks(options));
    }

    public ReadOptionConfig(int mask) {
        this.mask = mask;
        // CompatibleMode is the umbrella switch for all lenient syntax behaviours
        // NOTE: AllowUnquotedFieldNames is NOT forced: its generic key path is not
        // equivalent to the legacy bare-null-key exemption and hits parseKeyOfMap issues
        // StrictMode is the opposite umbrella: it forces off every lenient/compat option
        // (wins over CompatibleMode when both are given) and enables the extra strict string checks
        int m;
        if ((mask & ReadOption.StrictMode.value) != 0) {
            m = mask & ~(ReadOption.CompatibleMode.value | ReadOption.AllowSingleQuotes.value
                    | ReadOption.AllowLastEndComma.value | ReadOption.AllowComment.value
                    | ReadOption.AllowUnquotedFieldNames.value | ReadOption.UnMatchedEmptyAsNull.value
                    | ReadOption.UnknownEnumAsNull.value);
        } else {
            m = (mask & ReadOption.CompatibleMode.value) != 0
                    ? mask | ReadOption.AllowSingleQuotes.value
                    | ReadOption.AllowLastEndComma.value | ReadOption.AllowComment.value
                    : mask;
        }
        this.byteArrayFromHexString = (mask & ReadOption.ByteArrayFromHexString.value) != 0;
        this.unknownEnumAsNull = (m & ReadOption.UnknownEnumAsNull.value) != 0;
        this.allowSingleQuotes = (m & ReadOption.AllowSingleQuotes.value) != 0;
        this.allowUnquotedFieldNames = (m & ReadOption.AllowUnquotedFieldNames.value) != 0;
        this.allowComment = (m & ReadOption.AllowComment.value) != 0;
        this.allowLastEndComma = (m & ReadOption.AllowLastEndComma.value) != 0;
        this.useDefaultFieldInstance = (mask & ReadOption.UseDefaultFieldInstance.value) != 0;
        this.useBigDecimalAsDefault = (mask & ReadOption.UseBigDecimalAsDefault.value) != 0;
        this.disableCacheMapKey = (mask & ReadOption.DisableCacheMapKey.value) != 0;
        this.unMatchedEmptyAsNull = (m & ReadOption.UnMatchedEmptyAsNull.value) != 0;
        this.strictMode = (mask & ReadOption.StrictMode.value) != 0;
        this.compatibleMode = (m & ReadOption.CompatibleMode.value) != 0;
        // this.ignoreEscapeCheck = (mask & ReadOption.IgnoreEscapeCheck.value) != 0;
    }
}
