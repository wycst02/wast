package io.github.wycst.wast.json;

import io.github.wycst.wast.common.beans.ArrayQueueMap;
import io.github.wycst.wast.common.beans.DateTemplate;
import io.github.wycst.wast.common.reflect.GenericParameterizedType;
import io.github.wycst.wast.common.reflect.ReflectConsts;
import io.github.wycst.wast.common.reflect.UnsafeHelper;
import io.github.wycst.wast.common.utils.*;
import io.github.wycst.wast.json.exceptions.JSONException;

import java.io.Serializable;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;

/**
 * 类型反序列器
 *
 * @author wangy
 * @since 2022/6/18 5:59
 */
@SuppressWarnings({"all"})
public abstract class JSONTypeDeserializer {

    final static Map<Class<?>, JSONTypeDeserializer> GLOBAL_DESERIALIZERS = new HashMap<Class<?>, JSONTypeDeserializer>(32);

    final static CharSequenceImpl CHAR_SEQUENCE = new CharSequenceImpl();
    final static CharSequenceImpl CHAR = new CharSequenceImpl.CharImpl();
    // JDK16+Vector
    final static CharSequenceImpl STRING_VECTOR = new CharSequenceImpl.StringVectorImpl();
    // JDK9+
    final static CharSequenceImpl STRING_SWAR = new CharSequenceImpl.StringJDK9PlusImpl();
    final static CharSequenceImpl STRING_JDK16 = new CharSequenceImpl.StringJDK16PlusImpl();
    final static CharSequenceImpl CHAR_SEQUENCE_STRING;
    final static CharSequenceImpl STRING_SKIPPER = new CharSequenceImpl.Skipper();
    final static NumberImpl NUMBER = new NumberImpl();
    final static NumberImpl.Skipper NUMBER_SKIPPER = new NumberImpl.Skipper();
    final static NumberImpl.LongImpl NUMBER_LONG = new NumberImpl.LongImpl();
    final static NumberImpl NUMBER_INTEGER = new NumberImpl.IntegerImpl();
    final static NumberImpl NUMBER_SHORT = new NumberImpl.ShortImpl();
    final static NumberImpl NUMBER_BYTE = new NumberImpl.ByteImpl();
    final static NumberImpl NUMBER_FLOAT = new NumberImpl.FloatImpl();
    final static NumberImpl NUMBER_DOUBLE = new NumberImpl.DoubleImpl();
    final static NumberImpl NUMBER_BIGDECIMAL = new NumberImpl.BigDecimalImpl();
    final static NumberImpl NUMBER_BIGINTEGER = new NumberImpl.BigIntegerImpl();
    final static BinaryImpl BINARY = new BinaryImpl();
    final static BooleanImpl BOOLEAN = new BooleanImpl();
    final static DateImpl DATE = new DateImpl();
    final static EnumImpl ENUM = new EnumImpl();
    final static ClassImpl CLASS = new ClassImpl();
    final static AnnotationImpl ANNOTATION = new AnnotationImpl();
    final static SerializableImpl SERIALIZABLE_DESERIALIZER = new SerializableImpl(); // for java.io.Serializable

    // classname mapping
    static final ArrayQueueMap<String, Class<?>> CLASS_NAME_MAPPING = new ArrayQueueMap<String, Class<?>>(512);

    // any
    protected static JSONTypeDeserializer ANY;
    final static JSONTypeDeserializer ANY_SKIPPER = new AnyImpl.Skipper();

    final static int TYPE_BIGDECIMAL = 1;
    final static int TYPE_BIGINTEGER = 2;
    final static int TYPE_FLOAT = 3;
    final static int TYPE_DOUBLE = 4;

    static {
        CharSequenceImpl stringDeserializer;
        if (EnvUtils.JDK_9_PLUS) {
            // System.out.println("# wast_json supported_intrinsic_candidate -> " + SUPPORTED_INTRINSIC_CANDIDATE);
            if (JSONGeneral.SUPPORTED_INTRINSIC_CANDIDATE || (EnvUtils.JDK_16_PLUS && JSONVmOptions.isRequiredMemoryAlignment())) {
                stringDeserializer = STRING_JDK16;
            } else {
                if (JSONGeneral.ENABLE_VECTOR) {
                    stringDeserializer = STRING_VECTOR;
                } else {
                    stringDeserializer = STRING_SWAR;
                }
            }
        } else {
            stringDeserializer = new CharSequenceImpl.StringJDK8Impl();
        }
        CHAR_SEQUENCE_STRING = stringDeserializer;
    }

    final static ArrayImpl STRING_ARRAY = new ArrayImpl.StringArrayImpl(CHAR_SEQUENCE_STRING);
    final static ArrayImpl DOUBLE_ARRAY = new ArrayImpl.DoubleArrayImpl();
    final static ArrayImpl PRIMITIVE_DOUBLE_ARRAY = new ArrayImpl.PrimitiveDoubleArrayImpl();
    final static ArrayImpl FLOAT_ARRAY = new ArrayImpl.FloatArrayImpl();
    final static ArrayImpl PRIMITIVE_FLOAT_ARRAY = new ArrayImpl.PrimitiveFloatArrayImpl();
    final static ArrayImpl LONG_ARRAY = new ArrayImpl.LongArrayImpl();
    final static ArrayImpl PRIMITIVE_LONG_ARRAY = new ArrayImpl.PrimitiveLongArrayImpl();
    final static ArrayImpl.IntArrayImpl INTEGER_ARRAY = new ArrayImpl.IntArrayImpl();
    final static ArrayImpl.PrimitiveIntArrayImpl PRIMITIVE_INT_ARRAY = new ArrayImpl.PrimitiveIntArrayImpl();
    final static ArrayImpl BYTE_ARRAY = new ArrayImpl.ByteArrayImpl();

    static {
        putTypeDeserializer(GLOBAL_DESERIALIZERS, BOOLEAN, boolean.class, Boolean.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_LONG, long.class, Long.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_INTEGER, int.class, Integer.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_DOUBLE, double.class, Double.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_FLOAT, float.class, Float.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_SHORT, short.class, Short.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_BYTE, byte.class, Byte.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_BIGDECIMAL, BigDecimal.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, NUMBER_BIGINTEGER, BigInteger.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, STRING_ARRAY, String[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, DOUBLE_ARRAY, Double[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, PRIMITIVE_DOUBLE_ARRAY, double[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, FLOAT_ARRAY, Float[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, PRIMITIVE_FLOAT_ARRAY, float[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, LONG_ARRAY, Long[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, PRIMITIVE_LONG_ARRAY, long[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, INTEGER_ARRAY, Integer[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, PRIMITIVE_INT_ARRAY, int[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, BYTE_ARRAY, Byte[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, BINARY, byte[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, CHAR_SEQUENCE_STRING, String.class, CharSequence.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, CHAR_SEQUENCE, StringBuilder.class, StringBuffer.class, char[].class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, SERIALIZABLE_DESERIALIZER, Serializable.class);
        putTypeDeserializer(GLOBAL_DESERIALIZERS, CHAR, char.class, Character.class);
        JSONTypeExtensionDesr.initExtens();
    }

    static void putTypeDeserializer(Map<Class<?>, JSONTypeDeserializer> deserializerMap, JSONTypeDeserializer typeDeserializer, Class<?>... types) {
        for (Class<?> type : types) {
            deserializerMap.put(type, typeDeserializer);
        }
    }

    JSONTypeDeserializer ensureInitialized() {
        return this;
    }

    protected final static Object doDeserialize(JSONTypeDeserializer deserializer, CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
        return deserializer.deserialize(charSource, buf, fromIndex, parameterizedType, defaultValue, endToken, parseContext);
    }

    protected final static Object doDeserialize(JSONTypeDeserializer deserializer, CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
        return deserializer.deserialize(charSource, buf, fromIndex, parameterizedType, defaultValue, endToken, parseContext);
    }

    /***
     * 返回绑定类型
     *
     */
    protected <T> GenericParameterizedType<?> getGenericParameterizedType(Class<T> actualType) {
        return GenericParameterizedType.actualType(actualType);
    }

    /**
     * 跳过反序列
     */
    void skip(CharSource charSource, char[] buf, int fromIndex, int endToken, JSONParseContext parseContext) throws Exception {
        throw new UnsupportedOperationException();
    }

    /**
     * 跳过反序列
     */
    void skip(CharSource charSource, byte[] buf, int fromIndex, int endToken, JSONParseContext parseContext) throws Exception {
        throw new UnsupportedOperationException();
    }

    /**
     * 校验JSON是否正确(短路模式)
     */
    boolean validate(CharSource charSource, char[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
        throw new UnsupportedOperationException();
    }

    /**
     * 校验JSON是否正确(短路模式)
     */
    boolean validate(CharSource charSource, byte[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
        throw new UnsupportedOperationException();
    }

    /**
     * 核心反序列化
     */
    protected abstract Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception;

    /**
     * 拓展反序列化
     */
    protected abstract Object deserialize(CharSource charSource, byte[] bytes, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception;

    /**
     * 将字符串转化为指定实例
     */
    protected Object valueOf(String value, Class<?> actualType) throws Exception {
        throw new JSONException("string value \"" + value + "\" is not supported " + actualType);
    }

    /**
     * 是否支持以指定字符开头
     */
    protected boolean checkIfSupportedStartsWith(int c) {
        return true;
    }

    // 0、字符串序列化
    static class CharSequenceImpl extends JSONTypeDeserializer {

        @Override
        protected final boolean checkIfSupportedStartsWith(int c) {
            // null
            return c == '"' || c == '\'' || c == 'n';
        }

        @Override
        protected Object valueOf(String value, Class<?> actualType) throws Exception {
            if (actualType == char[].class) {
                return value.toCharArray();
            }
            if (actualType == StringBuilder.class) {
                return new StringBuilder(value);
            }
            if (actualType == StringBuffer.class) {
                return new StringBuffer(value);
            }
            return value;
        }

        protected void skip(CharSource source, char[] buf, int fromIndex, int endCh, JSONParseContext parseContext) throws Exception {
            if (EnvUtils.JDK_9_PLUS) {
                final String input = parseContext.input;
                int beginIndex = fromIndex + 1;
                int endIndex = input.indexOf(endCh, beginIndex);
                char prev = buf[endIndex - 1];
                while (prev == '\\') {
                    boolean prevEscapeFlag = true;
                    int j = endIndex - 1;
                    while (buf[--j] == '\\') {
                        prevEscapeFlag = !prevEscapeFlag;
                    }
                    if (prevEscapeFlag) {
                        endIndex = input.indexOf(endCh, endIndex + 1);
                        prev = buf[endIndex - 1];
                    } else {
                        break;
                    }
                }
                parseContext.endIndex = endIndex;
            } else {
                int offset = fromIndex + 1;
                final long quoteMask = endCh == '"' ? JSONGeneral.DOUBLE_QUOTE_CHAR_MASK : JSONGeneral.SINGLE_QUOTE_CHAR_MASK;  // 0xFFDDFFDDFFDDFFDDL : 0xFFD8FFD8FFD8FFD8L
                for (; ; ) {
                    char c = buf[offset = JSONGeneral.JSON_UTIL.ensureIndexOfQuoteOrBackslashChar(buf, offset, (char) endCh, quoteMask)];
                    if (c == endCh) {
                        parseContext.endIndex = offset;
                        return;
                    }
                    // if Backslash skip current and the next
                    offset += 2;
                }
            }
        }

        protected void skip(CharSource source, byte[] buf, int fromIndex, int endByte, JSONParseContext parseContext) throws Exception {
            int beginIndex = fromIndex + 1;
            if (EnvUtils.JDK_9_PLUS) {
                final String input = parseContext.input;
                int endIndex = JSONGeneral.JSON_UTIL.indexOf(input, buf, beginIndex, endByte); // input.indexOf(endCh, beginIndex);
                if (parseContext.validate && endIndex == -1) {
                    parseContext.validateFail = true;
                    return;
                }
                byte prev = buf[endIndex - 1];
                while (prev == '\\') {
                    boolean prevEscapeFlag = true;
                    int j = endIndex - 1;
                    while (buf[--j] == '\\') {
                        prevEscapeFlag = !prevEscapeFlag;
                    }
                    if (prevEscapeFlag) {
                        endIndex = JSONGeneral.JSON_UTIL.indexOf(input, buf, endIndex + 1, endByte); // input.indexOf(endByte, endIndex + 1);
                        if (parseContext.validate && endIndex == -1) {
                            parseContext.validateFail = true;
                            return;
                        }
                        prev = buf[endIndex - 1];
                    } else {
                        break;
                    }
                }
                parseContext.endIndex = endIndex;
                return;
            }

            // jdk8
            int i = fromIndex;
            while (buf[++i] != endByte) ;
            byte prev = buf[i - 1];
            while (prev == '\\') {
                boolean prevEscapeFlag = true;
                int j = i - 1;
                while (buf[--j] == '\\') {
                    prevEscapeFlag = !prevEscapeFlag;
                }
                if (prevEscapeFlag) {
                    while (buf[++i] != endByte) ;
                    prev = buf[i - 1];
                } else {
                    break;
                }
            }
            parseContext.endIndex = i;
        }

        // StringBuilder/StringBuffer/chars
        Object deserializeString(CharSource charSource, byte[] buf, int fromIndex, int endByte, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
            String value = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, endByte, parameterizedType, parseContext);
            Class<?> actualType = parameterizedType.getActualType();
            if (actualType == char[].class) {
                return value.toCharArray();
            } else if (actualType == StringBuilder.class) {
                return new StringBuilder(value);
            } else {
                return new StringBuffer(value);
            }
        }

        // StringBuilder/StringBuffer/chars
        Object deserializeString(CharSource charSource, char[] buf, int fromIndex, char endChar, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
            String value = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, endChar, parameterizedType, parseContext);
            Class<?> actualType = parameterizedType.getActualType();
            if (actualType == char[].class) {
                return value.toCharArray();
            } else if (actualType == StringBuilder.class) {
                return new StringBuilder(value);
            } else {
                return new StringBuffer(value);
            }
        }

        // String/StringBuffer/StringBuilder/char[]
        @Override
        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            if (beginChar == '"' || beginChar == '\'') {
                return deserializeString(charSource, buf, fromIndex, beginChar, parameterizedType, parseContext);
            } else if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            } else {
                if (parameterizedType == GenericParameterizedType.StringType) {
                    try {
                        NUMBER_SKIPPER.deserialize(charSource, buf, fromIndex, null, null, endToken, parseContext);
                        return new String(buf, fromIndex, parseContext.endIndex + 1 - fromIndex);
                    } catch (Throwable ignored) {
                    }
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "' for CharSequence, expected '\"' ");
            }
        }

        @Override
        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            byte b = buf[fromIndex];
            if (b == '"' || b == '\'') {
                return deserializeString(charSource, buf, fromIndex, b, parameterizedType, parseContext);
            } else if (b == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            } else {
                // 当类型为字符串时兼容number转化
                boolean isStringType = parameterizedType.getActualType() == String.class;
                if (isStringType) {
                    try {
                        NUMBER_SKIPPER.deserialize(charSource, buf, fromIndex, null, null, endToken, parseContext);
                        return new String(buf, fromIndex, parseContext.endIndex + 1 - fromIndex);
                    } catch (Throwable ignored) {
                    }
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "' for CharSequence, expected '\"' ");
            }
        }

        // JDK(6-8)
        final static class StringJDK8Impl extends CharSequenceImpl {

            String deserializeString(CharSource charSource, byte[] buf, int fromIndex, int endByte, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                int beginIndex = fromIndex + 1, i = beginIndex, count = 0;
                JSONCharArrayWriter writer = null;
                char[] chars = null;
                byte b;
                final long quoteMask = endByte == '"' ? JSONGeneral.DOUBLE_QUOTE_MASK : JSONGeneral.SINGLE_QUOTE_MASK;
                for (; ; ) {
                    b = buf[i = JSONGeneral.JSON_UTIL.ensureIndexOfQuoteOrBackslashOrUTF8Byte(buf, i, endByte, quoteMask)];
                    if (b == endByte) {
                        // endFlag
                        parseContext.endIndex = i;
                        if (writer == null) {
                            // ascii mode and no escape
                            return JSONMemoryHandle.createStringByAsciiBytesJDK8(buf, beginIndex, i);
                        } else {
                            if (i > beginIndex) {
                                count += JSONMemoryHandle.asciiBytesToChars(buf, beginIndex, i, chars, count);
                            }
                            return new String(chars, 0, count);
                        }
                    } else {
                        // '\' or the first byte of UTF-8 encoding
                        if (writer == null) {
                            writer = JSONGeneral.getContextWriter(parseContext);
                            chars = writer.ensureCapacity(buf.length);
                        }
                        if (i > beginIndex) {
                            count += JSONMemoryHandle.asciiBytesToChars(buf, beginIndex, i, chars, count);
                        }
                        if (b == JSONGeneral.ESCAPE_BACKSLASH) {
                            writer.count = count;
                            i = beginIndex = JSONGeneral.escapeNextBytes(buf, buf[i + 1], i, writer, parseContext);
                            count = writer.count;
                        } else if (b > -1) {
                            // scanner stopped on a raw control byte: strict rejects it, otherwise keep it in the value and scan from next byte
                            if (parseContext.optionConfig.strictMode) {
                                throw new JSONException("Syntax error, at pos " + i + ", unexpected unescaped control character in string");
                            }
                            beginIndex = i++;
                        } else {
                            do {
                                // b < 0
                                byte b1 = buf[++i];
                                // UTF-8 decode
                                int s = b >> 4;
                                // 读取字节b的前4位判断需要读取几个字节
                                if (s == -2) {
                                    // 1110 3个字节
                                    try {
                                        // 第1个字节的后4位 + 第2个字节的后6位 + 第3个字节的后6位
                                        byte b2 = buf[++i];
                                        int a = ((b & 0xf) << 12) | ((b1 & 0x3f) << 6) | (b2 & 0x3f);
                                        chars[count++] = (char) a;
                                    } catch (Throwable throwable) {
                                        throw new UnsupportedOperationException("utf-8 character error ");
                                    }
                                } else if (s == -3 || s == -4) {
                                    // (1100 1101) 2 bytes
                                    try {
                                        int a = ((b & 0x1f) << 6) | (b1 & 0x3f);
                                        chars[count++] = (char) a;
                                    } catch (Throwable throwable) {
                                        throw new UnsupportedOperationException("utf-8 character error ");
                                    }
                                } else if (s == -1) {
                                    // 1111 4个字节
                                    try {
                                        // 第1个字节的后4位 + 第2个字节的后6位 + 第3个字节的后6位 + 第4个字节的后6位
                                        byte b2 = buf[++i];
                                        byte b3 = buf[++i];
                                        int a = ((b & 0x7) << 18) | ((b1 & 0x3f) << 12) | ((b2 & 0x3f) << 6) | (b3 & 0x3f);
                                        if (Character.isSupplementaryCodePoint(a)) {
                                            chars[count++] = (char) ((a >>> 10)
                                                    + (Character.MIN_HIGH_SURROGATE - (Character.MIN_SUPPLEMENTARY_CODE_POINT >>> 10)));
                                            chars[count++] = (char) ((a & 0x3ff) + Character.MIN_LOW_SURROGATE);
                                        } else {
                                            chars[count++] = (char) a;
                                        }
                                    } catch (Throwable throwable) {
                                        throw new UnsupportedOperationException("utf-8 character error ");
                                    }
                                } else {
                                    throw new UnsupportedOperationException("utf-8 character error ");
                                }
                            } while ((b = buf[++i]) < 0);
                            beginIndex = i;
                        }
                    }
                }
            }

            @Override
            String deserializeString(CharSource source, char[] buf, int fromIndex, char endChar, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                int beginIndex = fromIndex + 1, i = beginIndex;
                JSONCharArrayWriter writer = null;
                char ch;
                boolean noEscapeFlag = true;
                final long quoteMask = endChar == '"' ? JSONGeneral.DOUBLE_QUOTE_CHAR_MASK : JSONGeneral.SINGLE_QUOTE_CHAR_MASK;
                for (; ; ) {
                    ch = buf[i = JSONGeneral.JSON_UTIL.ensureIndexOfQuoteOrBackslashChar(buf, i, endChar, quoteMask)];
                    if (ch == endChar) {
                        parseContext.endIndex = i;
                        int len = i - beginIndex;
                        if (noEscapeFlag) {
                            return JSONMemoryHandle.createStringJDK8(buf, beginIndex, len);
                        } else {
                            writer.write(buf, beginIndex, len);
                            return writer.toString();
                        }
                    } else {
                        if (writer == null) {
                            writer = JSONGeneral.getContextWriter(parseContext);
                            noEscapeFlag = false;
                        }
                        if (i > beginIndex) {
                            writer.write(buf, beginIndex, i - beginIndex);
                        }
                        i = beginIndex = JSONGeneral.escapeNextChars(buf, buf[i + 1], i, writer, parseContext);
                    }
                }
            }
        }

        // JDK(9-15)
        static class StringJDK9PlusImpl extends CharSequenceImpl {

            final String deserializeString(CharSource charSource, char[] buf, int fromIndex, char endChar, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                String source = parseContext.input;
                int beginIndex = fromIndex + 1, i = beginIndex;
                JSONCharArrayWriter writer = null;
                char ch;
                boolean noEscapeFlag = true;
                final long quoteMask = endChar == '"' ? JSONGeneral.DOUBLE_QUOTE_CHAR_MASK : JSONGeneral.SINGLE_QUOTE_CHAR_MASK;
                for (; ; ) {
                    ch = buf[i = JSONGeneral.JSON_UTIL.ensureIndexOfQuoteOrBackslashChar(buf, i, endChar, quoteMask)];
                    if (ch == endChar) {
                        parseContext.endIndex = i;
                        if (noEscapeFlag) {
                            return source.substring(beginIndex, i);
                        } else {
                            int len = i - beginIndex;
                            writer.write(buf, beginIndex, len);
                            return writer.toString();
                        }
                    } else {
                        if (writer == null) {
                            writer = JSONGeneral.getContextWriter(parseContext);
                            noEscapeFlag = false;
                        }
                        if (i > beginIndex) {
                            writer.write(buf, beginIndex, i - beginIndex);
                        }
                        i = beginIndex = JSONGeneral.escapeNextChars(buf, buf[i + 1], i, writer, parseContext);
                    }
                }
            }

            String deserializeString(CharSource charSource, byte[] buf, int fromIndex, int endByte, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                int beginIndex = fromIndex + 1, i = beginIndex;
                JSONCharArrayWriter writer = null;
                byte b;
                final long quoteMask = endByte == '"' ? JSONGeneral.DOUBLE_QUOTE_MASK : JSONGeneral.SINGLE_QUOTE_MASK;

                {
                    long result;
                    b = 0;
                    label_str:
                    {
                        final int offset = /*JSONUnsafe.BYTE_ARRAY_OFFSET + */i;
                        long v1 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset);
                        result = (((v1 ^ quoteMask) - 0x0101010101010101L) | ((v1 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v1 - 0x2020202020202020L)) & 0x8080808080808080L;
                        int rem;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            i += rem;
                            if ((b = buf[i]) == endByte) {
                                parseContext.endIndex = i;
                                return JSONMemoryHandle.createAsciiString(buf, beginIndex, rem);
                            } else {
                                break label_str;
                            }
                        }
                        long v2 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset + 8);
                        result = (((v2 ^ quoteMask) - 0x0101010101010101L) | ((v2 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v2 - 0x2020202020202020L)) & 0x8080808080808080L;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            int len = rem + 8;
                            i += len;
                            if ((b = buf[i]) == endByte) {
                                byte[] bytes = new byte[len];
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 0, v1);
                                if (rem > 0) {
                                    JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, rem, JSONMemoryHandle.JSON_ENDIAN.getLong(buf, i - 8));
                                }
                                parseContext.endIndex = i;
                                return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(bytes);
                            }
                            break label_str;
                        }
                        long v3 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset + 16);
                        result = (((v3 ^ quoteMask) - 0x0101010101010101L) | ((v3 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v3 - 0x2020202020202020L)) & 0x8080808080808080L;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            int len = rem + 16;
                            i += len;
                            if ((b = buf[i]) == endByte) {
                                parseContext.endIndex = i;
                                byte[] bytes = new byte[len];
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 0, v1);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 8, v2);
                                if (rem > 0) {
                                    JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, rem + 8, JSONMemoryHandle.JSON_ENDIAN.getLong(buf, i - 8));
                                }
                                return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(bytes);
                            }
                            break label_str;
                        }
                        long v4 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset + 24);
                        result = (((v4 ^ quoteMask) - 0x0101010101010101L) | ((v4 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v4 - 0x2020202020202020L)) & 0x8080808080808080L;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            int len = rem + 24;
                            i += len;
                            if ((b = buf[i]) == endByte) {
                                parseContext.endIndex = i;
                                byte[] bytes = new byte[len];
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 0, v1);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 8, v2);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 16, v3);
                                if (rem > 0) {
                                    JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, rem + 16, JSONMemoryHandle.JSON_ENDIAN.getLong(buf, i - 8));
                                }
                                return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(bytes);
                            }
                            break label_str;
                        }
                        long v5 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset + 32);
                        result = (((v5 ^ quoteMask) - 0x0101010101010101L) | ((v5 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v5 - 0x2020202020202020L)) & 0x8080808080808080L;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            int len = rem + 32;
                            i += len;
                            if ((b = buf[i]) == endByte) {
                                parseContext.endIndex = i;
                                byte[] bytes = new byte[len];
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 0, v1);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 8, v2);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 16, v3);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 24, v4);
                                if (rem > 0) {
                                    JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, rem + 24, JSONMemoryHandle.JSON_ENDIAN.getLong(buf, i - 8));
                                }
                                return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(bytes);
                            }
                            break label_str;
                        }
                        long v6 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset + 40);
                        result = (((v6 ^ quoteMask) - 0x0101010101010101L) | ((v6 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v6 - 0x2020202020202020L)) & 0x8080808080808080L;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            int len = rem + 40;
                            i += len;
                            if ((b = buf[i]) == endByte) {
                                parseContext.endIndex = i;
                                byte[] bytes = new byte[len];
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 0, v1);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 8, v2);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 16, v3);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 24, v4);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 32, v5);
                                if (rem > 0) {
                                    JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, rem + 32, JSONMemoryHandle.JSON_ENDIAN.getLong(buf, i - 8));
                                }
                                return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(bytes);
                            }
                            break label_str;
                        }
                        long v7 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset + 48);
                        result = (((v7 ^ quoteMask) - 0x0101010101010101L) | ((v7 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v7 - 0x2020202020202020L)) & 0x8080808080808080L;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            int len = rem + 48;
                            i += len;
                            if ((b = buf[i]) == endByte) {
                                parseContext.endIndex = i;
                                byte[] bytes = new byte[len];
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 0, v1);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 8, v2);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 16, v3);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 24, v4);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 32, v5);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 40, v6);
                                if (rem > 0) {
                                    JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, rem + 40, JSONMemoryHandle.JSON_ENDIAN.getLong(buf, i - 8));
                                }
                                return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(bytes);
                            }
                            break label_str;
                        }
                        long v8 = JSONMemoryHandle.JSON_ENDIAN.getLong(buf, offset + 56);
                        result = (((v8 ^ quoteMask) - 0x0101010101010101L) | ((v8 ^ 0x5C5C5C5C5C5C5C5CL) - 0x0101010101010101L) | (v8 - 0x2020202020202020L)) & 0x8080808080808080L;
                        if (result != 0) {
                            rem = JSONUtil.offsetTokenBytes(result);
                            int len = rem + 56;
                            i += len;
                            if ((b = buf[i]) == endByte) {
                                parseContext.endIndex = i;
                                byte[] bytes = new byte[len];
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 0, v1);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 8, v2);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 16, v3);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 24, v4);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 32, v5);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 40, v6);
                                JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, 48, v7);
                                if (rem > 0) {
                                    JSONMemoryHandle.JSON_ENDIAN.putLong(bytes, rem + 48, JSONMemoryHandle.JSON_ENDIAN.getLong(buf, i - 8));
                                }
                                return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(bytes);
                            }
                            break label_str;
                        }
                        i += 64;
                    }
                    if (result != 0) {
                        writer = JSONGeneral.getContextWriter(parseContext);
                        writer.ensureCapacity(buf.length);
                        charSource.writeString(writer, parseContext.input, buf, beginIndex, i - beginIndex);
                        if (b == JSONGeneral.ESCAPE_BACKSLASH) {
                            i = beginIndex = JSONGeneral.escapeNextBytes(buf, buf[i + 1], i, writer, parseContext);
                        } else if (b > -1) {
                            // scanner stopped on a raw control byte: strict rejects it, otherwise keep it in the value and scan from next byte
                            if (parseContext.optionConfig.strictMode) {
                                throw new JSONException("Syntax error, at pos " + i + ", unexpected unescaped control character in string");
                            }
                            beginIndex = i++;
                        } else {
                            i = beginIndex = JSONGeneral.decodeUTF8Bytes(buf, i, b, writer);
                        }
                    }
                }

                for (; ; ) {
                    b = buf[i = JSONGeneral.JSON_UTIL.ensureIndexOfQuoteOrBackslashOrUTF8Byte(buf, i, endByte, quoteMask)];
                    if (b == endByte) {
                        // endFlag
                        parseContext.endIndex = i;
                        if (writer == null) {
                            // ascii mode and no escape
                            return parseContext.input.substring(beginIndex, i); // return JSONMemoryHandle.JSON_ENDIAN_UNSAFE.createAsciiString(buf, beginIndex, i - beginIndex);
                        } else {
                            if (i > beginIndex) {
                                charSource.writeString(writer, parseContext.input, buf, beginIndex, i - beginIndex);
                            }
                            return writer.toString();
                        }
                    } else {
                        // '\' or the first byte of UTF-8 encoding
                        if (writer == null) {
                            writer = JSONGeneral.getContextWriter(parseContext);
                            writer.ensureCapacity(buf.length);
                        }
                        if (i > beginIndex) {
                            charSource.writeString(writer, parseContext.input, buf, beginIndex, i - beginIndex);
                        }
                        if (b == JSONGeneral.ESCAPE_BACKSLASH) {
                            i = beginIndex = JSONGeneral.escapeNextBytes(buf, buf[i + 1], i, writer, parseContext);
                        } else if (b > -1) {
                            // scanner stopped on a raw control byte: strict rejects it, otherwise keep it in the value and scan from next byte
                            if (parseContext.optionConfig.strictMode) {
                                throw new JSONException("Syntax error, at pos " + i + ", unexpected unescaped control character in string");
                            }
                            beginIndex = i++;
                        } else {
                            i = beginIndex = JSONGeneral.decodeUTF8Bytes(buf, i, b, writer);
                        }
                    }
                }
            }
        }

        // JDK17+ with jdk.incubator.vector api
        final static class StringVectorImpl extends StringJDK9PlusImpl {

            String deserializeString(CharSource charSource, byte[] buf, int fromIndex, int endByte, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                int beginIndex = fromIndex + 1, i = beginIndex;
                JSONCharArrayWriter writer = null;
                byte b;
                final long quoteMask = endByte == '"' ? JSONGeneral.DOUBLE_QUOTE_MASK : JSONGeneral.SINGLE_QUOTE_MASK;
                for (; ; ) {
                    b = buf[i = JSONGeneral.JSON_UTIL.ensureIndexOfQuoteOrBackslashOrUTF8Byte(buf, i, endByte, quoteMask)];
                    if (b == endByte) {
                        // endFlag
                        parseContext.endIndex = i;
                        if (writer == null) {
                            // ascii mode and no escape
                            return JSONMemoryHandle.createAsciiString(buf, beginIndex, i - beginIndex);
                        } else {
                            if (i > beginIndex) {
                                charSource.writeString(writer, parseContext.input, buf, beginIndex, i - beginIndex);
                            }
                            return writer.toString();
                        }
                    } else {
                        // '\' or the first byte of UTF-8 encoding
                        if (writer == null) {
                            writer = JSONGeneral.getContextWriter(parseContext);
                            writer.ensureCapacity(buf.length);
                        }
                        if (i > beginIndex) {
                            charSource.writeString(writer, parseContext.input, buf, beginIndex, i - beginIndex);
                        }
                        if (b == JSONGeneral.ESCAPE_BACKSLASH) {
                            i = beginIndex = JSONGeneral.escapeNextBytes(buf, buf[i + 1], i, writer, parseContext);
                        } else if (b > -1) {
                            // scanner stopped on a raw control byte: strict rejects it, otherwise keep it in the value and scan from next byte
                            if (parseContext.optionConfig.strictMode) {
                                throw new JSONException("Syntax error, at pos " + i + ", unexpected unescaped control character in string");
                            }
                            beginIndex = i++;
                        } else {
                            do {
                                // b < 0
                                byte b1 = buf[++i];
                                // UTF-8 decode
                                int s = b >> 4;
                                // 读取字节b的前4位判断需要读取几个字节
                                if (s == -2) {
                                    // 1110 3个字节
                                    try {
                                        // 第1个字节的后4位 + 第2个字节的后6位 + 第3个字节的后6位
                                        byte b2 = buf[++i];
                                        int a = ((b & 0xf) << 12) | ((b1 & 0x3f) << 6) | (b2 & 0x3f);
                                        writer.writeDirect((char) a);
                                    } catch (Throwable throwable) {
                                        throw new UnsupportedOperationException("utf-8 character error ");
                                    }
                                } else if (s == -3 || s == -4) {
                                    // (1100 1101) 2 bytes
                                    try {
                                        int a = ((b & 0x1f) << 6) | (b1 & 0x3f);
                                        writer.writeDirect((char) a);
                                    } catch (Throwable throwable) {
                                        throw new UnsupportedOperationException("utf-8 character error ");
                                    }
                                } else if (s == -1) {
                                    // 1111 4个字节
                                    try {
                                        // 第1个字节的后4位 + 第2个字节的后6位 + 第3个字节的后6位 + 第4个字节的后6位
                                        byte b2 = buf[++i];
                                        byte b3 = buf[++i];
                                        int a = ((b & 0x7) << 18) | ((b1 & 0x3f) << 12) | ((b2 & 0x3f) << 6) | (b3 & 0x3f);
                                        if (Character.isSupplementaryCodePoint(a)) {
                                            writer.writeDirect((char) ((a >>> 10)
                                                    + (Character.MIN_HIGH_SURROGATE - (Character.MIN_SUPPLEMENTARY_CODE_POINT >>> 10))));
                                            writer.writeDirect((char) ((a & 0x3ff) + Character.MIN_LOW_SURROGATE));
                                        } else {
                                            writer.writeDirect((char) a);
                                        }
                                    } catch (Throwable throwable) {
                                        throw new UnsupportedOperationException("utf-8 character error ");
                                    }
                                } else {
                                    throw new UnsupportedOperationException("utf-8 character error:  " + JSONGeneral.createErrorContextText(buf, i - 1));
                                }
                            } while ((b = buf[++i]) < 0);
                            beginIndex = i;
                            // i = beginIndex = decodeUTF8Bytes(buf, i, b, writer);
                        }
                    }
                }
            }
        }

        // JDK(16+)
        final static class StringJDK16PlusImpl extends CharSequenceImpl {

            String deserializeString(CharSource charSource, char[] buf, int fromIndex, char endChar, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                int beginIndex = fromIndex + 1;
                String source = parseContext.input;
                int endIndex = source.indexOf(endChar, beginIndex);
                if (!parseContext.checkEscapeBackslashJDK16(source, beginIndex, endIndex)) {
                    parseContext.endIndex = endIndex;
                    return new String(buf, beginIndex, endIndex - beginIndex);
                }
                // must exist \\ in range {beginIndex, endIndex}
                JSONCharArrayWriter writer = JSONGeneral.getContextWriter(parseContext);
                do {
                    int escapeIndex = parseContext.getEscapeOffset();
                    if (escapeIndex > beginIndex) {
                        writer.write(buf, beginIndex, escapeIndex - beginIndex);
                    }
                    beginIndex = JSONGeneral.escapeNextChars(buf, buf[escapeIndex + 1], escapeIndex, writer, parseContext);
                    if (beginIndex > endIndex) {
                        endIndex = source.indexOf(endChar, endIndex + 1);
                    }
                } while (parseContext.checkEscapeBackslashJDK16(source, beginIndex, endIndex));

                parseContext.endIndex = endIndex;
                writer.write(source, beginIndex, endIndex - beginIndex);
                return writer.toString();
            }

            String deserializeString(CharSource charSource, byte[] buf, int fromIndex, int endByte, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                String source = parseContext.input;
                int beginIndex = fromIndex + 1;
                // int endIndex = JSON_UTIL.indexOf(source, buf, beginIndex, endByte);
                int endIndex = source.indexOf(endByte, beginIndex);
                if (!parseContext.checkEscapeBackslashJDK16(source, beginIndex, endIndex)) {
                    if (parseContext.optionConfig.strictMode) {
                        JSONGeneral.JSON_UTIL.checkUnescapedControlBytes(buf, beginIndex, endIndex);
                    }
                    parseContext.endIndex = endIndex;
                    return charSource.substring(source, buf, beginIndex, endIndex);
                }
                JSONCharArrayWriter writer = JSONGeneral.getContextWriter(parseContext);
                do {
                    int escapeIndex = parseContext.getEscapeOffset();
                    if (escapeIndex > beginIndex) {
                        charSource.writeString(writer, source, buf, beginIndex, escapeIndex - beginIndex);
                    }
                    beginIndex = JSONGeneral.escapeNextBytes(buf, buf[escapeIndex + 1], escapeIndex, writer, parseContext);
                    if (beginIndex > endIndex) {
                        endIndex = source.indexOf(endByte, endIndex + 1);
                    }
                } while (parseContext.checkEscapeBackslashJDK16(source, beginIndex, endIndex));
                // endIndex is final here, the whole raw range is covered
                if (parseContext.optionConfig.strictMode) {
                    JSONGeneral.JSON_UTIL.checkUnescapedControlBytes(buf, fromIndex + 1, endIndex);
                }
                parseContext.endIndex = endIndex;
                charSource.writeString(writer, parseContext.input, buf, beginIndex, endIndex - beginIndex);
                return writer.toString();
            }
        }

        static final class CharImpl extends CharSequenceImpl {

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return value.charAt(0);
            }

            @Override
            protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
                char firstChar = buf[fromIndex];
                switch (firstChar) {
                    case '\'':
                    case '\"': {
                        char result = 0;
                        String value = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, firstChar, null, parseContext);
                        if (value != null && !value.isEmpty()) {
                            result = value.charAt(0);
                        }
                        return result;
                    }
                    case 'n': {
                        return parseNull(buf, fromIndex, parseContext);
                    }
                    default: {
                        // numbder
                        short value = (Short) NUMBER_SHORT.deserialize(charSource, buf, fromIndex, parameterizedType, instance, endToken, parseContext);
                        return (char) value;
                    }
                }
            }

            @Override
            protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
                byte firstByte = buf[fromIndex];
                switch (firstByte) {
                    case '\'':
                    case '\"': {
                        char result = 0;
                        String value = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, firstByte, null, parseContext);
                        if (value != null && !value.isEmpty()) {
                            result = value.charAt(0);
                        }
                        return result;
                    }
                    case 'n': {
                        return parseNull(buf, fromIndex, parseContext);
                    }
                    default: {
                        // numbder
                        short value = (Short) NUMBER_SHORT.deserialize(charSource, buf, fromIndex, parameterizedType, defaultValue, endToken, parseContext);
                        return (char) value;
                    }
                }
            }
        }

        final static class Skipper extends CharSequenceImpl {
            @Override
            Object deserializeString(CharSource charSource, char[] buf, int fromIndex, char endChar, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                try {
                    skip(charSource, buf, fromIndex, endChar, parseContext);
                } catch (Exception e) {
                    throw e instanceof JSONException ? (JSONException) e : new JSONException(e.getMessage(), e);
                }
                return null;
            }

            @Override
            Object deserializeString(CharSource charSource, byte[] buf, int fromIndex, int endByte, GenericParameterizedType<?> parameterizedType, JSONParseContext parseContext) {
                try {
                    skip(charSource, buf, fromIndex, endByte, parseContext);
                } catch (Exception e) {
                    throw e instanceof JSONException ? (JSONException) e : new JSONException(e.getMessage(), e);
                }
                return null;
            }
        }
    }

    // 1、number
    static class NumberImpl extends JSONTypeDeserializer {

        @Override
        protected final boolean checkIfSupportedStartsWith(int c) {
            // null
            return c == '.' || c == '-' || c == '+' || c == 'n' || NumberUtils.isDigit(c);
        }

        protected NumberImpl() {
        }

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return JSON.parseDouble(value);
        }

        final static int leadingZeros(byte[] buf, int offset) {
            // Dealing with performance issues eg: 0.00000000000000000123, count the number of leading zeros
            int zeros = 0;
            int c;
            for (; ; ) {
                c = buf[++offset];
                if (c == 48) {
                    ++zeros;
                } else if (c != '.') {
                    return zeros;
                }
            }
        }

        final static int leadingZeros(char[] buf, int offset) {
            int zeros = 0;
            int c;
            for (; ; ) {
                c = buf[++offset];
                if (c == 48) {
                    ++zeros;
                } else if (c != '.') {
                    return zeros;
                }
            }
        }

        protected Class<?> getDefaultInternalType() {
            return Number.class;
        }

        protected static final Object numberNotMatch(int beginChar, char[] buf, final int offset, GenericParameterizedType<?> parameterizedType, NumberImpl deserializer, JSONParseContext parseContext) throws Exception {
            if (beginChar == 'n') {
                parseNull(buf, offset, parseContext);
                Class<?> actualNumberType = parameterizedType != null ? parameterizedType.getActualType() : deserializer.getDefaultInternalType();
                return ObjectUtils.defaulValue(actualNumberType);
            } else if (beginChar == '"' || beginChar == '\'') {
                int fromIndex = offset;
                // 兼容字符串转化,存在嵌套\"\"问题
                char c = buf[++fromIndex];
                if (c == beginChar) {
                    // discovered empty ""
                    if (parseContext.optionConfig.unMatchedEmptyAsNull) {
                        parseContext.endIndex = fromIndex;
                        return null;
                    }
                    // if return null?
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", unexpected empty string '" + c + "' when parsing a number, use ReadOption.UnMatchedEmptyAsNull to support");
                }
                Number result = (Number) deserializer.deserialize(null, buf, fromIndex, parameterizedType, null, beginChar, parseContext);
                int endIndex = parseContext.endIndex;
                if (buf[++endIndex] != beginChar) {
                    throw new JSONException("Syntax error, for input: \"" + new String(buf, offset, endIndex - offset) + "\", unable to cannot be converted as number");
                }
                parseContext.endIndex = endIndex;
                // 兼容类型处理
                return ObjectUtils.toTypeNumber(result, parameterizedType.getActualType());
            } else {
                throw new JSONException("Syntax error, at pos " + offset + ", unexpected character '" + (char) beginChar + "' when try parsing a number");
            }
        }

        protected static final Object numberNotMatch(int beginChar, byte[] buf, final int offset, GenericParameterizedType<?> parameterizedType, NumberImpl deserializer, JSONParseContext parseContext) throws Exception {
            if (beginChar == 'n') {
                parseNull(buf, offset, parseContext);
                Class<?> actualNumberType = parameterizedType != null ? parameterizedType.getActualType() : deserializer.getDefaultInternalType();
                return ObjectUtils.defaulValue(actualNumberType);
            } else if (beginChar == '"' || beginChar == '\'') {
                int fromIndex = offset;
                // 兼容字符串转化,存在嵌套\"\"问题
                byte c = buf[++fromIndex];
                if (c == beginChar) {
                    // discovered empty ""
                    if (parseContext.optionConfig.unMatchedEmptyAsNull) {
                        parseContext.endIndex = fromIndex;
                        return null;
                    }
                    // if return null?
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", unexpected empty string '" + (char) c + "' when parsing a number, use ReadOption.UnMatchedEmptyAsNull to support");
                }
                Number result = (Number) deserializer.deserialize(null, buf, fromIndex, parameterizedType, null, beginChar, parseContext);
                int endIndex = parseContext.endIndex;
                if (buf[++endIndex] != beginChar) {
                    throw new JSONException("Syntax error, for input: \"" + new String(buf, offset, endIndex - offset) + "\", unable to cannot be converted as number");
                }
                parseContext.endIndex = endIndex;
                // 兼容类型处理
                return ObjectUtils.toTypeNumber(result, parameterizedType.getActualType());
            } else {
                throw new JSONException("Syntax error, at pos " + offset + ", unexpected character '" + (char) beginChar + "' when try parsing a number");
            }
        }

        protected final Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            switch (beginChar) {
                case '1':
                case '2':
                case '3':
                case '4':
                case '5':
                case '6':
                case '7':
                case '8':
                case '9': {
                    return deserializeNumber(beginChar & 0xf, false, 1, buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                }
                default: {
                    switch (beginChar) {
                        case '+': {
                            if (!parseContext.optionConfig.compatibleMode) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: JSON numbers must not start with '+', use ReadOption.CompatibleMode to permit");
                            return deserializeNumber(0, false, -leadingZeros(buf, fromIndex), buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                        }
                        case '0': {
                            if (!parseContext.optionConfig.compatibleMode && NumberUtils.isDigit(buf[fromIndex + 1])) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: JSON numbers must not have leading zeros, use ReadOption.CompatibleMode to permit");
                            return deserializeNumber(0, false, -leadingZeros(buf, fromIndex), buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                        }
                        case '-': {
                            if (!parseContext.optionConfig.compatibleMode) {
                                char next = buf[fromIndex + 1];
                                if (!NumberUtils.isDigit(next)) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: digits required after '-', use ReadOption.CompatibleMode to permit");
                                if (next == '0' && NumberUtils.isDigit(buf[fromIndex + 2])) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: JSON numbers must not have leading zeros, use ReadOption.CompatibleMode to permit");
                            }
                            return deserializeNumber(0, true, -leadingZeros(buf, fromIndex), buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                        }
                        default: {
                            return numberNotMatch(beginChar, buf, fromIndex, parameterizedType, this, parseContext);
                        }
                    }
                }
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            switch (beginByte) {
                case 49:
                case 50:
                case 51:
                case 52:
                case 53:
                case 54:
                case 55:
                case 56:
                case 57:
                    return deserializeNumber(beginByte & 0xF, false, 1, buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                case '+': {
                    if (!parseContext.optionConfig.compatibleMode) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: JSON numbers must not start with '+', use ReadOption.CompatibleMode to permit");
                    return deserializeNumber(0, false, -leadingZeros(buf, fromIndex), buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                }
                case '0': {
                    if (!parseContext.optionConfig.compatibleMode && NumberUtils.isDigit(buf[fromIndex + 1])) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: JSON numbers must not have leading zeros, use ReadOption.CompatibleMode to permit");
                    return deserializeNumber(0, false, -leadingZeros(buf, fromIndex), buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                }
                case '-': {
                    if (!parseContext.optionConfig.compatibleMode) {
                        byte next = buf[fromIndex + 1];
                        if (!NumberUtils.isDigit(next)) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: digits required after '-', use ReadOption.CompatibleMode to permit");
                        if (next == '0' && NumberUtils.isDigit(buf[fromIndex + 2])) throw new JSONException("Syntax error, at pos " + fromIndex + ", invalid number: JSON numbers must not have leading zeros, use ReadOption.CompatibleMode to permit");
                    }
                    return deserializeNumber(0, true, -leadingZeros(buf, fromIndex), buf, fromIndex, fromIndex + 1, parameterizedType, endToken, parseContext);
                }
                default: {
                    return numberNotMatch(beginByte, buf, fromIndex, parameterizedType, this, parseContext);
                }
            }
        }

        static void checkNumberDigits(int cnt) {
            if (cnt > JSONVmOptions.MAX_NUMBER_DIGITS) {
                throw new JSONException("Number too long: " + cnt + " digits, limit is " + JSONVmOptions.MAX_NUMBER_DIGITS);
            }
        }

        final static Number parseNumber(char[] buf, int fromIndex, int offset, long value, int cnt, boolean negative, int endToken, int returnType, JSONParseContext parseContext) {
            int decimalCount = 0, initCnt = cnt, e10 = 0, mode = 0, suffix = 0, i = offset;
            boolean expNegative = false;
            char ch;
            do {
                while (NumberUtils.isDigit((ch = buf[i]))) {
                    value = (value << 3) + (value << 1) + (ch & 0xf);
                    ++cnt;
                    ++i;
                }
                if (ch == '.') {
                    // 小数点模式
                    mode = 1;
                    // direct scan numbers
                    while (NumberUtils.isDigit((ch = buf[++i]))) {
                        value = (value << 3) + (value << 1) + (ch & 0xf);
                        ++decimalCount;
                        ++cnt;
                    }
                    if (decimalCount == 0 && !parseContext.optionConfig.compatibleMode) throw new JSONException("Syntax error, at pos " + i + ", invalid number: digits required after '.', use ReadOption.CompatibleMode to permit");
                }
                if (ch <= ' ') {
                    while ((ch = buf[++i]) <= ' ') ;
                }
                if (ch == ',' || ch == endToken) {
                    break;
                }
                if (ch == 'E' || ch == 'e') {
                    // 科学计数法(浮点模式)
                    mode = 2;
                    ch = buf[++i];
                    if ((expNegative = ch == '-') || ch == '+') {
                        ch = buf[++i];
                    }
                    if (NumberUtils.isDigit(ch)) {
                        e10 = (ch & 0xf);
                        while (NumberUtils.isDigit(ch = buf[++i])) {
                            e10 = (e10 << 3) + (e10 << 1) + (ch & 0xf);
                        }
                    } else if (!parseContext.optionConfig.compatibleMode) throw new JSONException("Syntax error, at pos " + i + ", invalid number: digits required after exponent, use ReadOption.CompatibleMode to permit");
                    if (ch <= ' ') {
                        while ((ch = buf[++i]) <= ' ') ;
                    }
                    if (ch == ',' || ch == endToken) {
                        break;
                    }
                }
                switch (ch) {
                    case 'l':
                    case 'L': {
                        suffix = 1;
                        while ((ch = buf[++i]) <= ' ') ;
                        if (ch == ',' || ch == endToken) {
                            break;
                        }
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + ch + "', context text by '" + contextErrorAt + "'");
                    }
                    case 'f':
                    case 'F': {
                        suffix = 2;
                        while ((ch = buf[++i]) <= ' ') ;
                        if (ch == ',' || ch == endToken) {
                            break;
                        }
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + ch + "', context text by '" + contextErrorAt + "'");
                    }
                    case 'd':
                    case 'D': {
                        suffix = 3;
                        while ((ch = buf[++i]) <= ' ') ;
                        if (ch == ',' || ch == endToken) {
                            break;
                        }
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + ch + "', context text by '" + contextErrorAt + "'");
                    }
                    default: {
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + ch + "', context text by '" + contextErrorAt + "'");
                    }
                }
                break;
            } while (false);

            // end
            int endIndex = i - 1;
            parseContext.endIndex = endIndex;
            boolean isTypeDouble = returnType == TYPE_DOUBLE;
            if (isTypeDouble || returnType == TYPE_FLOAT) {
                if (cnt > 18 && (cnt > 19 || value < 0)) {
                    // Compatible with double in abnormal length
                    // Get the top 18 significant digits
                    value = 0;
                    cnt = initCnt;
                    int j = fromIndex, decimalPointIndex = endIndex;
                    decimalCount = 0;
                    for (; j < i; ++j) {
                        if (NumberUtils.isDigit(ch = buf[j])) {
                            if (cnt++ < 18) {
                                value = value * 10 + (ch & 0xf);
                            }
                            if (j > decimalPointIndex) {
                                ++decimalCount;
                            }
                        } else {
                            if (ch == '.') {
                                decimalPointIndex = j;
                            } else if (ch == 'e' || ch == 'E') {
                                break;
                            }
                        }
                        if (cnt >= 18 && decimalCount > 0) break;
                    }
                    decimalCount -= cnt - 18;
                }
                if (isTypeDouble) {
                    double dv = NumberUtils.scientificToIEEEDouble(value, expNegative ? e10 + decimalCount : decimalCount - e10);
                    return negative ? -dv : dv;
                } else {
                    float fv = NumberUtils.scientificToIEEEFloat(value, expNegative ? e10 + decimalCount : decimalCount - e10);
                    return negative ? -fv : fv;
                }
            } else {
                switch (returnType) {
                    case TYPE_BIGDECIMAL: {
                        if (cnt > 18 && (cnt > 19 || value < 0)) {
                            checkNumberDigits(cnt);
                            // BigDecimal by String input
                            while (buf[endIndex] <= ' ') {
                                --endIndex;
                            }
                            return new BigDecimal(buf, fromIndex, endIndex - fromIndex + 1);
                        }
                        value = negative ? -value : value;
                        return BigDecimal.valueOf(value, expNegative ? e10 + decimalCount : decimalCount - e10);
                    }
                    case TYPE_BIGINTEGER: {
                        if (cnt > 18 && (cnt > 19 || value < 0)) {
                            checkNumberDigits(cnt);
                            // BigInteger by String input
                            while (buf[endIndex] <= ' ') {
                                --endIndex;
                            }
                            return new BigInteger(new String(buf, fromIndex, endIndex - fromIndex + 1));
                        }
                        value = negative ? -value : value;
                        return BigInteger.valueOf(value);
                    }
                }
            }

            // int / long / BigInteger
            if (mode == 0) {
                if (cnt > 18 && (cnt > 19 || value < 0)) {
                    // BigInteger
                    checkNumberDigits(cnt);
                    while (buf[endIndex] <= ' ') {
                        --endIndex;
                    }
                    return new BigInteger(new String(buf, fromIndex, endIndex - fromIndex + 1));
                }
                value = negative ? -value : value;
                if (suffix > 0) {
                    switch (suffix) {
                        case 1:
                            return value;
                        case 2:
                            return (float) value;
                    }
                    return value;
                }
                if (value <= Integer.MAX_VALUE && value >= Integer.MIN_VALUE) {
                    return (int) value;
                }
                return value;
            } else {
                if (cnt > 18 && (cnt > 19 || value < 0)) {
                    checkNumberDigits(cnt);
                    while (buf[endIndex] <= ' ') {
                        --endIndex;
                    }
                    return new BigDecimal(buf, fromIndex, endIndex - fromIndex + 1);
                }
                e10 = expNegative ? -e10 - decimalCount : e10 - decimalCount;
                double doubleVal = NumberUtils.scientificToIEEEDouble(value, -e10);
                doubleVal = negative ? -doubleVal : doubleVal;
                if (suffix > 0) {
                    switch (suffix) {
                        case 1:
                            return (long) doubleVal;
                        case 2:
                            return (float) doubleVal;
                    }
                    return doubleVal;
                }
                return doubleVal;
            }
        }

        final static Number parseNumber(byte[] buf, int fromIndex, int offset, long value, int cnt, boolean negative, int endToken, int returnType, JSONParseContext parseContext) {
            int decimalCount = 0, initCnt = cnt, e10 = 0, mode = 0, suffix = 0, i = offset;
            boolean expNegative = false;
            byte b;
            label_num:
            {
                int v;
                while ((v = JSONMemoryHandle.JSON_ENDIAN.digits2Bytes(buf, i)) != -1) {
                    value = value * 100 + v;
                    cnt += 2;
                    i += 2;
                }
                if (NumberUtils.isDigit(b = buf[i])) {
                    value = (value << 3) + (value << 1) + (b & 0xF);
                    b = buf[++i];
                    ++cnt;
                }
                if (b == '.') {
                    mode = 1;
                    if ((v = JSONMemoryHandle.JSON_ENDIAN.digits2Bytes(buf, ++i)) != -1) {
                        value = value * 100 + v;
                        int begin = i;
                        value = JSONGeneral.parseDecimalDigits(value, buf, begin + 2, parseContext);
                        b = buf[i = parseContext.endIndex];
                        int digitNum = i - begin;
                        cnt += digitNum;
                        decimalCount += digitNum;
                    } else {
                        if (NumberUtils.isDigit(b = buf[i])) {
                            value = (value << 3) + (value << 1) + (b & 0xF);
                            b = buf[++i];
                            ++cnt;
                            ++decimalCount;
                        }
                    }
                    if (decimalCount == 0 && !parseContext.optionConfig.compatibleMode) throw new JSONException("Syntax error, at pos " + i + ", invalid number: digits required after '.', use ReadOption.CompatibleMode to permit");
                }
                if (JSONGeneral.isWhiteSpace(b)) {
                    // while ((b = buf[++i]) <= ' ') ;
                    b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (b == ',' || b == endToken) {
                    break label_num;
                }
                if (b == 'E' || b == 'e') {
                    // 科学计数法(浮点模式)
                    mode = 2;
                    b = buf[++i];
                    if ((expNegative = b == '-') || b == '+') {
                        b = buf[++i];
                    }
                    if (NumberUtils.isDigit(b)) {
                        e10 = (b & 0xF);
                        while (NumberUtils.isDigit(b = buf[++i])) {
                            e10 = (e10 << 3) + (e10 << 1) + (b & 0xF);
                        }
                    } else if (!parseContext.optionConfig.compatibleMode) throw new JSONException("Syntax error, at pos " + i + ", invalid number: digits required after exponent, use ReadOption.CompatibleMode to permit");
                    if (JSONGeneral.isWhiteSpace(b)) {
                        while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                    }
                    if (b == ',' || b == endToken) {
                        break label_num;
                    }
                }
                switch (b) {
                    case 'l':
                    case 'L': {
                        suffix = 1;
                        while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                        if (b == ',' || b == endToken) {
                            break label_num;
                        }
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + (char) endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                    }
                    case 'f':
                    case 'F': {
                        suffix = 2;
                        while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                        if (b == ',' || b == endToken) {
                            break label_num;
                        }
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + (char) endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                    }
                    case 'd':
                    case 'D': {
                        suffix = 3;
                        while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                        if (b == ',' || b == endToken) {
                            break label_num;
                        }
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + (char) endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                    }
                    default: {
                        String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + (char) endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                    }
                }
            }

            // end
            int endIndex = i - 1;
            parseContext.endIndex = endIndex;
            boolean isTypeDouble = returnType == TYPE_DOUBLE;
            if (isTypeDouble || returnType == TYPE_FLOAT) {
                if (cnt > 18 && (cnt > 19 || value < 0)) {
                    // Compatible with double in abnormal length
                    // Get the top 18 significant digits
                    value = 0;
                    cnt = initCnt;
                    int j = fromIndex, decimalPointIndex = endIndex;
                    decimalCount = 0;
                    for (; j < i; ++j) {
                        if (NumberUtils.isDigit(b = buf[j])) {
                            if (cnt++ < 18) {
                                value = value * 10 + (b & 0xF);
                            }
                            if (j > decimalPointIndex) {
                                ++decimalCount;
                            }
                        } else {
                            if (b == '.') {
                                decimalPointIndex = j;
                            } else if (b == 'e' || b == 'E') {
                                break;
                            }
                        }
                        if (cnt >= 18 && decimalCount > 0) break;
                    }
                    decimalCount -= cnt - 18;
                }
                if (isTypeDouble) {
                    double dv = NumberUtils.scientificToIEEEDouble(value, expNegative ? e10 + decimalCount : decimalCount - e10);
                    return negative ? -dv : dv;
                } else {
                    float fv = NumberUtils.scientificToIEEEFloat(value, expNegative ? e10 + decimalCount : decimalCount - e10);
                    return negative ? -fv : fv;
                }
            } else {
                switch (returnType) {
                    case TYPE_BIGDECIMAL: {
                        if (cnt > 18 && (cnt > 19 || value < 0)) {
                            checkNumberDigits(cnt);
                            // BigDecimal by String input
                            while (buf[endIndex] <= ' ') {
                                --endIndex;
                            }
                            return new BigDecimal(new String(buf, fromIndex, endIndex - fromIndex + 1));
                        }
                        value = negative ? -value : value;
                        return BigDecimal.valueOf(value, expNegative ? e10 + decimalCount : decimalCount - e10);
                    }
                    case TYPE_BIGINTEGER: {
                        if (cnt > 18 && (cnt > 19 || value < 0)) {
                            checkNumberDigits(cnt);
                            // BigInteger by String input
                            while (buf[endIndex] <= ' ') {
                                --endIndex;
                            }
                            return new BigInteger(new String(buf, fromIndex, endIndex - fromIndex + 1));
                        }
                        value = negative ? -value : value;
                        return BigInteger.valueOf(value);
                    }
                }
            }

            // int / long / BigInteger
            if (mode == 0) {
                if (cnt > 18 && (cnt > 19 || value < 0)) {
                    // BigInteger
                    checkNumberDigits(cnt);
                    while (buf[endIndex] <= ' ') {
                        --endIndex;
                    }
                    return new BigInteger(new String(buf, fromIndex, endIndex - fromIndex + 1));
                }
                value = negative ? -value : value;
                if (suffix > 0) {
                    switch (suffix) {
                        case 1:
                            return value;
                        case 2:
                            return (float) value;
                    }
                    return value;
                }
                if (value <= Integer.MAX_VALUE && value >= Integer.MIN_VALUE) {
                    return (int) value;
                }
                return value;
            } else {
                if (cnt > 18 && (cnt > 19 || value < 0)) {
                    checkNumberDigits(cnt);
                    while (buf[endIndex] <= ' ') {
                        --endIndex;
                    }
                    return new BigDecimal(new String(buf, fromIndex, endIndex - fromIndex + 1));
                }
                e10 = expNegative ? -e10 - decimalCount : e10 - decimalCount;
                double doubleVal = NumberUtils.scientificToIEEEDouble(value, -e10);
                doubleVal = negative ? -doubleVal : doubleVal;
                if (suffix > 0) {
                    switch (suffix) {
                        case 1:
                            return (long) doubleVal;
                        case 2:
                            return (float) doubleVal;
                    }
                    return doubleVal;
                }
                return doubleVal;
            }
        }

        protected final static long deserializeInteger(long value, boolean negative, int cnt, char[] buf, int fromIndex, int offset, int endToken, JSONParseContext parseContext) {
            int i = offset, val;
            char ch;
            while ((val = JSONMemoryHandle.JSON_ENDIAN.digits2Chars(buf, i)) != -1) {
                value = value * 100 + val;
                i += 2;
            }
            if (NumberUtils.isDigit(ch = buf[i])) {
                value = (value << 3) + (value << 1) + (ch & 0xF);
                ch = buf[++i];
            }
            if (ch == JSONGeneral.COMMA || ch == endToken) {
                parseContext.endIndex = i - 1;
                return negative ? -value : value;
            }
            if (ch <= JSONGeneral.WHITE_SPACE || ch == 'L' || ch == 'l') {
                while ((ch = buf[++i]) <= JSONGeneral.WHITE_SPACE) ;
                if (ch == JSONGeneral.COMMA || ch == endToken) {
                    parseContext.endIndex = i - 1;
                    return negative ? -value : value;
                }
                String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("For input string: \"" + new String(buf, offset, i - offset + 1) + "\", expected ',' or '" + endToken + "', but found '" + ch + "', context text by '" + contextErrorAt + "'");
            }
            // forward default deserialize
            return parseNumber(buf, fromIndex, i, value, cnt + i - offset, negative, endToken, TYPE_DOUBLE, parseContext).longValue();
        }

        protected final static long deserializeInteger(long value, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, int endToken, JSONParseContext parseContext) {
            int i = offset, val;
            byte b;
            while ((val = JSONMemoryHandle.JSON_ENDIAN.digits2Bytes(buf, i)) != -1) {
                value = value * 100 + val;
                i += 2;
            }
            if (NumberUtils.isDigit(b = buf[i])) {
                value = (value << 3) + (value << 1) + (b & 0xF);
                b = buf[++i];
            }
            if (b == JSONGeneral.COMMA || b == endToken) {
                parseContext.endIndex = i - 1;
                return negative ? -value : value;
            }
            if (b <= JSONGeneral.WHITE_SPACE || b == 'L' || b == 'l') {
                while ((b = buf[++i]) <= JSONGeneral.WHITE_SPACE) ;
                if (b == JSONGeneral.COMMA || b == endToken) {
                    parseContext.endIndex = i - 1;
                    return negative ? -value : value;
                }
                String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("For input string: \"" + new String(buf, offset, i - offset + 1) + "\", expected ',' or '" + endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
            }
            // forward default deserialize
            return parseNumber(buf, fromIndex, i, value, cnt + i - offset, negative, endToken, TYPE_DOUBLE, parseContext).longValue();
        }

        protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
            if (parameterizedType == GenericParameterizedType.AnyType || parameterizedType == null) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, 0, parseContext);
            }
            if (parameterizedType == GenericParameterizedType.BigDecimalType) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_BIGDECIMAL, parseContext);
            }
            Number value = parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, 0, parseContext);
            return ObjectUtils.toTypeNumber(value, parameterizedType.getActualType());
        }

        protected Number deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
            if (parameterizedType == GenericParameterizedType.AnyType || parameterizedType == null) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, 0, parseContext);
            }
            if (parameterizedType == GenericParameterizedType.BigDecimalType) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_BIGDECIMAL, parseContext);
            }
            // not supported
            Number value = parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, 0, parseContext);
            return ObjectUtils.toTypeNumber(value, parameterizedType.getActualType());
        }

        final static class LongImpl extends NumberImpl {
            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return deserializeInteger(initValue, negative, cnt, buf, fromIndex, offset, endToken, parseContext);
            }

            @Override
            protected Object deserialize(CharSource charSource, byte[] buf, final int offset, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
                int i = offset;
                byte b = buf[i];
                final byte beginByte = b;
                boolean negative;
                if ((negative = b == '-') || b == '+') {
                    ++i;
                }
                long value = JSONGeneral.parseDecimalDigits(0, buf, i, parseContext);
                b = buf[i = parseContext.endIndex];
                if (b == JSONGeneral.COMMA || b == endToken) {
                    parseContext.endIndex = i - 1;
                    return negative ? -value : value;
                }
                if (b <= JSONGeneral.WHITE_SPACE || b == 'L' || b == 'l') {
                    while ((b = buf[++i]) <= JSONGeneral.WHITE_SPACE) ;
                    if (b == JSONGeneral.COMMA || b == endToken) {
                        parseContext.endIndex = i - 1;
                        return negative ? -value : value;
                    }
                    String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("For input string: \"" + new String(buf, offset, i - offset + 1) + "\", expected ',' or '" + endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                }
                if (i == offset /*&& beginByte == 'n' || beginByte == '"' || beginByte == '\''*/) {
                    return numberNotMatch(beginByte, buf, offset, parameterizedType, this, parseContext);
                }
                return parseNumber(buf, offset, i, value, i - offset, negative, endToken, TYPE_DOUBLE, parseContext).longValue();
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return Long.parseLong(value);
            }

            @Override
            protected Class<?> getDefaultInternalType() {
                return long.class;
            }
        }

        final static class IntegerImpl extends NumberImpl {
            protected Integer deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return (int) deserializeInteger(initValue, negative, cnt, buf, fromIndex, offset, endToken, parseContext);
            }

            protected Integer deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return (int) deserializeInteger(initValue, negative, cnt, buf, fromIndex, offset, endToken, parseContext);
            }

            @Override
            protected Integer deserialize(CharSource charSource, byte[] buf, final int offset, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
                int i = offset, value = 0, val;
                byte b = buf[i];
                boolean negative;
                if ((negative = b == '-') || b == '+') {
                    ++i;
                }
                while ((val = JSONMemoryHandle.JSON_ENDIAN.digits2Bytes(buf, i)) != -1) {
                    value = value * 100 + val;
                    i += 2;
                }
                if (NumberUtils.isDigit(b = buf[i])) {
                    value = (value << 3) + (value << 1) + (b & 0xF);
                    b = buf[++i];
                }
                if (b == JSONGeneral.COMMA || b == endToken) {
                    parseContext.endIndex = i - 1;
                    return negative ? -value : value;
                }
                return withEndInteger(b, i == offset, negative, value, buf, i, offset, parameterizedType, endToken, parseContext);
            }

            private static Integer withEndInteger(byte b, boolean notMatch, boolean negative, int value, byte[] buf, final int offset, int begin, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) throws Exception {
                int i = offset;
                if (b <= JSONGeneral.WHITE_SPACE || b == 'L' || b == 'l') {
                    while ((b = buf[++i]) <= JSONGeneral.WHITE_SPACE) ;
                    if (b == JSONGeneral.COMMA || b == endToken) {
                        parseContext.endIndex = i - 1;
                        return negative ? -value : value;
                    }
                    String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("For input string: \"" + new String(buf, begin, i - begin + 1) + "\", expected ',' or '" + endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                }
                if (notMatch) {
                    return (Integer) numberNotMatch(buf[offset], buf, offset, parameterizedType, NUMBER_INTEGER, parseContext);
                }
                return parseNumber(buf, begin, i, value, i - begin, negative, endToken, TYPE_DOUBLE, parseContext).intValue();
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return Integer.parseInt(value);
            }

            @Override
            protected Class<?> getDefaultInternalType() {
                return int.class;
            }
        }

        final static class ShortImpl extends NumberImpl {
            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return (short) deserializeInteger(initValue, negative, cnt, buf, fromIndex, offset, endToken, parseContext);
            }

            protected Number deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return (short) deserializeInteger(initValue, negative, cnt, buf, fromIndex, offset, endToken, parseContext);
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return Short.parseShort(value);
            }

            @Override
            protected Class<?> getDefaultInternalType() {
                return short.class;
            }
        }

        final static class ByteImpl extends NumberImpl {
            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return (byte) deserializeInteger(initValue, negative, cnt, buf, fromIndex, offset, endToken, parseContext);
            }

            protected Number deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return (byte) deserializeInteger(initValue, negative, cnt, buf, fromIndex, offset, endToken, parseContext);
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return Byte.parseByte(value);
            }

            @Override
            protected Class<?> getDefaultInternalType() {
                return byte.class;
            }
        }

        final static class DoubleImpl extends NumberImpl {
            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_DOUBLE, parseContext);
            }

            protected Number deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_DOUBLE, parseContext);
            }

            @Override
            protected Class<?> getDefaultInternalType() {
                return double.class;
            }
        }

        final static class FloatImpl extends NumberImpl {
            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_FLOAT, parseContext);
            }

            protected Number deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_FLOAT, parseContext);
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return Float.parseFloat(value);
            }

            @Override
            protected Class<?> getDefaultInternalType() {
                return float.class;
            }
        }

        final static class BigDecimalImpl extends NumberImpl {
            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_BIGDECIMAL, parseContext);
            }

            protected Number deserializeNumber(long value, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                // if(true) return parseNumber(buf, fromIndex, offset, value, cnt, negative, endToken, TYPE_BIGDECIMAL, parseContext);
                int decimalCount = 0, e10 = 0, i = offset;
                boolean expNegative = false;
                byte b;
                do {
                    while (NumberUtils.isDigit((b = buf[i]))) {
                        value = (value << 3) + (value << 1) + (b & 0xf);
                        ++cnt;
                        ++i;
                    }
                    if (b == '.') {
                        int begin = i + 1;
                        value = JSONGeneral.parseDecimalDigits(value, buf, begin, parseContext);
                        b = buf[i = parseContext.endIndex];
                        int digitNum = i - begin;
                        cnt += digitNum;
                        decimalCount += digitNum;
                    }
                    if (JSONGeneral.isWhiteSpace(b)) {
                        b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                    }
                    if (b == ',' || b == endToken) {
                        break;
                    }
                    if (b == 'E' || b == 'e') {
                        b = buf[++i];
                        if ((expNegative = b == '-') || b == '+') {
                            b = buf[++i];
                        }
                        if (NumberUtils.isDigit(b)) {
                            e10 = (b & 0xF);
                            while (NumberUtils.isDigit(b = buf[++i])) {
                                e10 = (e10 << 3) + (e10 << 1) + (b & 0xF);
                            }
                        }
                        if (JSONGeneral.isWhiteSpace(b)) {
                            while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                        }
                        if (b == ',' || b == endToken) {
                            break;
                        }
                    }
                    switch (b) {
                        case 'l':
                        case 'L':
                        case 'f':
                        case 'F':
                        case 'd':
                        case 'D': {
                            while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                            if (b == ',' || b == endToken) {
                                break;
                            }
                            String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + (char) endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                        }
                        default: {
                            String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("For input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + (char) endToken + "', but found '" + (char) b + "', context text by '" + contextErrorAt + "'");
                        }
                    }
                    break;
                } while (false);

                // end
                int endIndex = i - 1;
                parseContext.endIndex = endIndex;
                if (cnt > 18 && (cnt > 19 || value < 0)) {
                    checkNumberDigits(cnt);
                    // if overflow uses string construction method
                    while (buf[endIndex] <= ' ') {
                        --endIndex;
                    }
                    return new BigDecimal(new String(buf, fromIndex, endIndex - fromIndex + 1));
                }
                value = negative ? -value : value;
                return BigDecimal.valueOf(value, expNegative ? e10 + decimalCount : decimalCount - e10);
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return new BigDecimal(value);
            }
        }

        final static class BigIntegerImpl extends NumberImpl {
            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_BIGINTEGER, parseContext);
            }

            protected Number deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                return parseNumber(buf, fromIndex, offset, initValue, cnt, negative, endToken, TYPE_BIGINTEGER, parseContext);
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return new BigInteger(value);
            }
        }

        final static class Skipper extends NumberImpl {

            protected Number deserializeNumber(long initValue, boolean negative, int cnt, char[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                int i = offset;
                char ch;
                do {
                    ch = buf[i = JSONGeneral.skipDigits(buf, i)];
                    if (ch == '.') {
                        // while (NumberUtils.isDigit((ch = buf[++i]))) ;
                        ch = buf[i = JSONGeneral.skipDigits(buf, ++i)];
                    }
                    if (ch <= ' ') {
                        ch = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                    }
                    if (ch == ',' || ch == endToken) {
                        break;
                    }
                    if (ch == 'E' || ch == 'e') {
                        ch = buf[++i];
                        if (ch == '-' || ch == '+') {
                            ch = buf[++i];
                        }
                        if (NumberUtils.isDigit(ch)) {
                            while (NumberUtils.isDigit(ch = buf[++i])) ;
                        }
                        if (ch <= ' ') {
                            while ((ch = buf[++i]) <= ' ') ;
                        }
                        if (ch == ',' || ch == endToken) {
                            break;
                        }
                    }
                    switch (ch) {
                        case 'l':
                        case 'L':
                        case 'f':
                        case 'F':
                        case 'd':
                        case 'D': {
                            while ((ch = buf[++i]) <= ' ') ;
                            if (ch == ',' || ch == endToken) {
                                break;
                            }
                            if (parseContext.validate) {
                                parseContext.validateFail = true;
                                return null;
                            }
                            String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("skip input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + ch + "', context text by '" + contextErrorAt + "'");
                        }
                        default: {
                            if (parseContext.validate) {
                                parseContext.validateFail = true;
                                return null;
                            }
                            String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("skip input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + ch + "', context text by '" + contextErrorAt + "'");
                        }
                    }
                    break;
                } while (false);
                parseContext.endIndex = i - 1;
                return null;
            }

            protected Number deserializeNumber(long initValue, boolean negative, int cnt, byte[] buf, int fromIndex, int offset, GenericParameterizedType<?> parameterizedType, int endToken, JSONParseContext parseContext) {
                int i = offset;
                byte b;
                do {
                    while (NumberUtils.isDigit((b = buf[i]))) {
                        ++i;
                    }
                    if (b == '.') {
                        while (NumberUtils.isDigit((b = buf[++i]))) ;
                    }
                    if (JSONGeneral.isWhiteSpace(b)) {
                        b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                    }
                    if (b == ',' || b == endToken) {
                        break;
                    }
                    if (b == 'E' || b == 'e') {
                        b = buf[++i];
                        if (b == '-' || b == '+') {
                            b = buf[++i];
                        }
                        if (NumberUtils.isDigit(b)) {
                            while (NumberUtils.isDigit(b = buf[++i])) ;
                        }
                        if (JSONGeneral.isWhiteSpace(b)) {
                            while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                        }
                        if (b == ',' || b == endToken) {
                            break;
                        }
                    }
                    switch (b) {
                        case 'l':
                        case 'L':
                        case 'f':
                        case 'F':
                        case 'd':
                        case 'D': {
                            while (JSONGeneral.isWhiteSpace(b = buf[++i])) ;
                            if (b == ',' || b == endToken) {
                                break;
                            }
                            if (parseContext.validate) {
                                parseContext.validateFail = true;
                                return null;
                            }
                            String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("skip input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + b + "', context text by '" + contextErrorAt + "'");
                        }
                        default: {
                            if (parseContext.validate) {
                                parseContext.validateFail = true;
                                return null;
                            }
                            String contextErrorAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("skip input string: \"" + new String(buf, fromIndex, i - fromIndex + 1) + "\", expected ',' or '" + endToken + "', but found '" + b + "', context text by '" + contextErrorAt + "'");
                        }
                    }
                    break;
                } while (false);
                parseContext.endIndex = i - 1;
                return null;
            }
        }
    }

    // 2、boolean
    final static class BooleanImpl extends JSONTypeDeserializer {

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return value.equals("true");
        }

        @Override
        protected boolean checkIfSupportedStartsWith(int c) {
            return c == 't' || c == 'f' || c == 'n';
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            if (beginChar == 't') {
                return parseTrue(buf, fromIndex, parseContext);
            } else if (beginChar == 'f') {
                return parseFalse(buf, fromIndex, parseContext);
            } else {
                if (beginChar == 'n' && parameterizedType.getActualType() == Boolean.class) {
                    return parseNull(buf, fromIndex, parseContext);
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "' for boolean Type, expected 't' or 'f'");
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            if (beginByte == 't') {
                return parseTrue(buf, fromIndex, parseContext);
            } else if (beginByte == 'f') {
                return parseFalse(buf, fromIndex, parseContext);
            } else {
                if (beginByte == 'n' && parameterizedType.getActualType() == Boolean.class) {
                    return parseNull(buf, fromIndex, parseContext);
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) beginByte + "' for Boolean Type, expected 't' or 'f'");
            }
        }
    }

    // 3、日期
    static class DateImpl extends JSONTypeDeserializer {

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return JSONGeneral.matchDate(JSONGeneral.getChars(value), 0, value.length(), null, (Class<? extends Date>) actualType);
        }

        /**
         * Default模式将自动匹配日期
         */
        protected Object deserializeDate(char[] buf, int from, int to, Class<? extends Date> dateCls) {
            return JSONGeneral.matchDate(buf, from + 1, to - 1, null, dateCls);
        }

        /**
         * Default模式将自动匹配日期(byte[])
         */
        protected Object deserializeDate(byte[] buf, int from, int to, Class<? extends Date> dateCls) {
            return JSONGeneral.matchDate(buf, from + 1, to - 1, null, dateCls);
        }

        // 通过字符数组解析
        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            switch (beginChar) {
                case '\'':
                case '"': {
                    CHAR_SEQUENCE.skip(charSource, buf, fromIndex, beginChar, parseContext);
                    int endStringIndex = parseContext.endIndex;
                    Class<? extends Date> dateCls = (Class<? extends Date>) parameterizedType.getActualType();
                    return deserializeDate(buf, fromIndex, endStringIndex + 1, dateCls);
                }
                case 'n': {
                    return parseNull(buf, fromIndex, parseContext);
                }
                case '{': {
                    try {
                        return JSONStore.INSTANCE.OBJECT_DESER.deserializeObject(charSource, buf, fromIndex, parameterizedType, instance, parseContext.enter());
                    } finally {
                        parseContext.leave();
                    }
                }
                default: {
                    // long
                    long timestamp = (Long) NUMBER_LONG.deserialize(charSource, buf, fromIndex, GenericParameterizedType.LongType, null, endToken, parseContext);
                    return JSONGeneral.parseDate(timestamp, (Class<? extends Date>) parameterizedType.getActualType());
                }
            }
        }

        // 通过字节数组解析
        protected Object deserialize(CharSource charSource, byte[] bytes, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = bytes[fromIndex];
            switch (beginByte) {
                case '\'':
                case '"': {
                    CHAR_SEQUENCE.skip(charSource, bytes, fromIndex, beginByte, parseContext);
                    int endStringIndex = parseContext.endIndex;
                    Class<? extends Date> dateCls = (Class<? extends Date>) parameterizedType.getActualType();
                    return deserializeDate(bytes, fromIndex, endStringIndex + 1, dateCls);
                }
                case 'n': {
                    return parseNull(bytes, fromIndex, parseContext);
                }
                case '{': {
                    try {
                        return JSONStore.INSTANCE.OBJECT_DESER.deserializeObject(charSource, bytes, fromIndex, parameterizedType, instance, parseContext.enter());
                    } finally {
                        parseContext.leave();
                    }
                }
                default: {
                    // long
                    long timestamp = (Long) NUMBER_LONG.deserialize(charSource, bytes, fromIndex, GenericParameterizedType.LongType, null, endToken, parseContext);
                    return JSONGeneral.parseDate(timestamp, (Class<? extends Date>) parameterizedType.getActualType());
                }
            }
        }

        final static class DateInstanceImpl extends DateImpl {

            String pattern;
            int patternType;
            DateTemplate dateTemplate;
            String timezone;

            public DateInstanceImpl(GenericParameterizedType<?> genericParameterizedType, JSONPropertyDefinition property) {
                genericParameterizedType.getClass();
                String timezoneAt = property.timezone();
                if (!timezoneAt.isEmpty()) {
                    timezone = timezoneAt;
                }
                String patternAt = property.pattern();
                if (!patternAt.isEmpty()) {
                    pattern = patternAt;
                    patternType = JSONGeneral.getPatternType(pattern);
                }

                if (patternType == 4) {
                    dateTemplate = new DateTemplate(pattern);
                }
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return JSONGeneral.parseDateValueOfString(JSONGeneral.getChars(value), -1, value.length() + 1, pattern, patternType, dateTemplate, timezone, (Class<? extends Date>) actualType);
            }

            protected Object deserializeDate(char[] buf, int from, int to, Class<? extends Date> dateCls) {
                return JSONGeneral.parseDateValueOfString(buf, from, to, pattern, patternType, dateTemplate, timezone, dateCls);
            }

            protected Object deserializeDate(byte[] buf, int from, int to, Class<? extends Date> dateCls) {
                return JSONGeneral.parseDateValueOfString(buf, from, to, pattern, patternType, dateTemplate, timezone, dateCls);
            }
        }
    }

    // 4、Enum
    static class EnumImpl extends JSONTypeDeserializer {

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return Enum.valueOf((Class) actualType, value);
        }

        protected Enum deserializeEnumName(CharSource charSource, char[] buf, int fromIndex, int endToken, Class enumCls, JSONParseContext parseContext) {
            String name = (String) CHAR_SEQUENCE.deserializeString(charSource, buf, fromIndex, (char) endToken, GenericParameterizedType.StringType, parseContext);
            try {
                return Enum.valueOf(enumCls, name);
            } catch (RuntimeException exception) {
                if (parseContext.optionConfig.unknownEnumAsNull) {
                    return null;
                } else {
                    throw exception;
                }
            }
        }

        protected Enum deserializeEnumName(CharSource charSource, byte[] buf, int fromIndex, int endByte, Class enumCls, JSONParseContext parseContext) {
            String name = (String) CHAR_SEQUENCE.deserializeString(charSource, buf, fromIndex, endByte, GenericParameterizedType.StringType, parseContext);
            try {
                return Enum.valueOf(enumCls, name);
            } catch (RuntimeException exception) {
                if (parseContext.optionConfig.unknownEnumAsNull) {
                    return null;
                } else {
                    throw exception;
                }
            }
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            Class<?> clazz = parameterizedType.getActualType();

            if (beginChar == '"' || beginChar == '\'') {
                return deserializeEnumName(charSource, buf, fromIndex, beginChar, clazz, parseContext);
            } else if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            } else {
                // number
                Integer ordinal = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, fromIndex, GenericParameterizedType.IntType, null, endToken, parseContext);
                Enum[] values = (Enum[]) getEnumConstants(clazz);
                if (values != null && ordinal < values.length)
                    return values[ordinal];
                throw new JSONException("Syntax error, at pos " + fromIndex + ", ordinal " + ordinal + " cannot cannot be converted as Enum " + clazz + "");
            }
        }

        protected Object getEnumConstants(Class<?> clazz) {
            return clazz.getEnumConstants();
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte b = buf[fromIndex];
            Class clazz = parameterizedType.getActualType();

            if (b == '"' || b == '\'') {
                return deserializeEnumName(charSource, buf, fromIndex, b, clazz, parseContext);
            } else if (b == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            } else {
                // number
                Integer ordinal = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, fromIndex, GenericParameterizedType.IntType, null, endToken, parseContext);
                Enum[] values = (Enum[]) clazz.getEnumConstants();
                if (values != null && ordinal < values.length)
                    return values[ordinal];
                throw new JSONException("Syntax error, at pos " + fromIndex + ", ordinal " + ordinal + " cannot cannot be converted as Enum " + clazz + "");
            }
        }

        final static class EnumInstanceImpl extends EnumImpl {

            private final Enum[] values;
            private final JSONValueMatcher<Enum> enumValueMatcher;

            public EnumInstanceImpl(Enum[] values, JSONValueMatcher<Enum> enumValueMatcher) {
                this.values = values;
                this.enumValueMatcher = enumValueMatcher;
            }

            @Override
            protected Object getEnumConstants(Class<?> clazz) {
                return values;
            }

            @Override
            protected Enum deserializeEnumName(CharSource charSource, char[] buf, int fromIndex, int endChar, Class enumCls, JSONParseContext parseContext) {
                int begin = fromIndex + 1, i = begin;
                Enum value = enumValueMatcher.matchValue(charSource, buf, i, endChar, parseContext);
                if (value == null) {
                    i = parseContext.endIndex;
                    if (buf[i - 1] == '\\') {
                        // skip
                        char ch, prev = 0;
                        while (((ch = buf[++i]) != endChar || prev == '\\')) {
                            prev = ch;
                        }
                    }
                    parseContext.endIndex = i;
                    if (parseContext.optionConfig.unknownEnumAsNull) {
                        return null;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unknown Enum name '" + new String(buf, fromIndex + 1, i - fromIndex - 1) + "' of EnumType " + enumCls);
                }
                return value;
            }

            @Override
            protected Enum deserializeEnumName(CharSource charSource, byte[] buf, int fromIndex, int endByte, Class enumCls, JSONParseContext parseContext) {
                int begin = fromIndex + 1, i = begin;
                Enum value = enumValueMatcher.matchValue(charSource, buf, i, endByte, parseContext);
                if (value == null) {
                    i = parseContext.endIndex;
                    if (buf[i - 1] == JSONGeneral.ESCAPE_BACKSLASH) {
                        // skip
                        byte b, prev = 0;
                        while (((b = buf[++i]) != endByte || prev == JSONGeneral.ESCAPE_BACKSLASH)) {
                            prev = b;
                        }
                    }
                    parseContext.endIndex = i;
                    if (parseContext.optionConfig.unknownEnumAsNull) {
                        return null;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unknown Enum name '" + new String(buf, fromIndex + 1, i - fromIndex - 1) + "' of EnumType " + enumCls);
                }
                return value;
            }
        }

        final static class EnumInstanceOptimizeImpl extends EnumImpl {

            private final Enum<?>[] values;
            final JSONKeyValueMap.EntryNode<Enum>[] valueEntryNodes;
            final int mask;

            public EnumInstanceOptimizeImpl(Enum<?>[] values, JSONValueMatcher<Enum> enumValueMatcher) {
                this.values = values;
                this.valueEntryNodes = enumValueMatcher.valueMapForChars.valueEntryNodes;
                this.mask = enumValueMatcher.valueMapForChars.mask;
            }

            @Override
            protected Object getEnumConstants(Class<?> clazz) {
                return values;
            }

            @Override
            protected Enum deserializeEnumName(CharSource charSource, char[] buf, int fromIndex, int endToken, Class enumCls, JSONParseContext parseContext) {
                int begin = fromIndex + 1, i = begin;
                Enum value = null;
                int c, c1;
                if ((c = buf[i]) != endToken) {
                    int hashValue = c;
                    if ((c = buf[++i]) != endToken && (c1 = buf[++i]) != endToken) {
                        hashValue += c + c1;
                        if ((c = buf[++i]) != endToken && (c1 = buf[++i]) != endToken) {
                            hashValue += c + c1;
                            while ((c = buf[++i]) != endToken && (c1 = buf[++i]) != endToken) {
                                hashValue += c + c1;
                            }
                        }
                    }
                    if (c != endToken) {
                        hashValue += c;
                    }
                    JSONKeyValueMap.EntryNode<Enum> entryNode = valueEntryNodes[hashValue & mask];
                    if (entryNode != null && entryNode.hash == hashValue) {
                        value = entryNode.value;
                    }
                }
                parseContext.endIndex = i;
                if (value == null) {
                    if (buf[i - 1] == '\\') {
                        // skip
                        char ch, prev = 0;
                        while (((ch = buf[++i]) != endToken || prev == '\\')) {
                            prev = ch;
                        }
                    }
                    parseContext.endIndex = i;
                    if (parseContext.optionConfig.unknownEnumAsNull) {
                        return null;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unknown Enum name '" + new String(buf, fromIndex + 1, i - fromIndex - 1) + "' of EnumType " + enumCls);
                }
                return value;
            }

            @Override
            protected Enum deserializeEnumName(CharSource charSource, byte[] buf, int fromIndex, int endToken, Class enumCls, JSONParseContext parseContext) {
                int begin = fromIndex + 1, i = begin;
                Enum value = null;
                int c, c1;
                if ((c = buf[i]) != endToken) {
                    int hashValue = c;
                    if ((c = buf[++i]) != endToken && (c1 = buf[++i]) != endToken) {
                        hashValue += c + c1;
                        if ((c = buf[++i]) != endToken && (c1 = buf[++i]) != endToken) {
                            hashValue += c + c1;
                            while ((c = buf[++i]) != endToken && (c1 = buf[++i]) != endToken) {
                                hashValue += c + c1;
                            }
                        }
                    }
                    if (c != endToken) {
                        hashValue += c;
                    }
                    JSONKeyValueMap.EntryNode<Enum> entryNode = valueEntryNodes[hashValue & mask];
                    if (entryNode != null && entryNode.hash == hashValue) {
                        value = entryNode.value;
                    }
                }
                parseContext.endIndex = i;
                if (value == null) {
                    if (buf[i - 1] == JSONGeneral.ESCAPE_BACKSLASH) {
                        byte b, prev = 0;
                        while (((b = buf[++i]) != endToken || prev == JSONGeneral.ESCAPE_BACKSLASH)) {
                            prev = b;
                        }
                    }
                    parseContext.endIndex = i;
                    if (parseContext.optionConfig.unknownEnumAsNull) {
                        return null;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unknown Enum name '" + new String(buf, fromIndex + 1, i - fromIndex - 1) + "' of EnumType " + enumCls);
                }
                return value;
            }
        }
    }

    // 4、Class
    final static class ClassImpl extends JSONTypeDeserializer {

        @Override
        protected Object valueOf(String value, Class<?> actualType) throws ClassNotFoundException {
            return getClassByName(value);
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            if (beginChar == '"' || beginChar == '\'') {
                String name = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, beginChar, GenericParameterizedType.StringType, parseContext);
                return getClassByName(name);
            }
            if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            }
            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
            throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "' for Class Type, expected '\"' ");
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            if (beginByte == '"' || beginByte == '\'') {
                String name = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, beginByte, GenericParameterizedType.StringType, parseContext);
                return getClassByName(name);
            }
            if (beginByte == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            }
            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
            throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) beginByte + "' for Class Type, expected '\"' ");
        }
    }

    // 6、Annotation
    final static class AnnotationImpl extends JSONTypeDeserializer {

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return null;
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            // not support
            ANY.skip(charSource, buf, fromIndex, endToken, parseContext);
            return null;
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            // not support
            ANY.skip(charSource, buf, fromIndex, endToken, parseContext);
            return null;
        }
    }

    // 7、byte[]
    final static class BinaryImpl extends JSONTypeDeserializer {

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return value.getBytes();
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {

            char beginChar = buf[fromIndex];
            switch (beginChar) {
                case 'n': {
                    return parseNull(buf, fromIndex, parseContext);
                }
                case '\'':
                case '"': {
                    // String
                    CHAR_SEQUENCE.skip(charSource, buf, fromIndex, beginChar, parseContext);
                    int endStringIndex = parseContext.endIndex;
                    return parseBytesOfBuf0(fromIndex, endStringIndex - fromIndex - 1, buf, parseContext);
                }
                case '[': {
                    try {
                        return JSONStore.INSTANCE.ARRAY_DESER.deserialize(charSource, buf, fromIndex, GenericParameterizedType.arrayType(byte.class), null, '\0', parseContext.enter());
                    } finally {
                        parseContext.leave();
                    }
                }
                default: {
                    // not support
                    throw new JSONException("Syntax error, from pos " + fromIndex + ", the beginChar '" + beginChar + "' mismatch type byte[] or Byte[] ");
                }
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            char beginChar = (char) beginByte;
            switch (beginChar) {
                case 'n': {
                    return parseNull(buf, fromIndex, parseContext);
                }
                case '\'':
                case '"': {
                    // String
                    CHAR_SEQUENCE.skip(charSource, buf, fromIndex, beginByte, parseContext);
                    int endStringIndex = parseContext.endIndex;
                    return parseBytesOfBuf0(fromIndex, endStringIndex - fromIndex - 1, buf, parseContext);
                }
                case '[': {
                    try {
                        return JSONStore.INSTANCE.ARRAY_DESER.deserialize(charSource, buf, fromIndex, GenericParameterizedType.arrayType(byte.class), null, endToken, parseContext.enter());
                    } finally {
                        parseContext.leave();
                    }
                }
                default: {
                    // not support
                    throw new JSONException("Syntax error, from pos " + fromIndex + ", the beginChar '" + beginChar + "' mismatch type byte[] or Byte[] ");
                }
            }
        }

        private static byte[] parseBytesOfBuf0(int fromIndex, int len, char[] buf, JSONParseContext parseContext) {
            if (parseContext.optionConfig.byteArrayFromHexString) {
                return JSONGeneral.hexString2Bytes(buf, fromIndex + 1, len);
            } else {
                return Base64Utils.decode(buf, fromIndex + 1, len);
            }
        }

        private static byte[] parseBytesOfBuf0(int fromIndex, int len, byte[] buf, JSONParseContext parseContext) {
            if (parseContext.optionConfig.byteArrayFromHexString) {
                return JSONGeneral.hexString2Bytes(buf, fromIndex + 1, len);
            } else {
                return Base64Utils.decode(buf, fromIndex + 1, len);
            }
        }
    }

    // 8、数组
    static class ArrayImpl extends JSONTypeDeserializer {
        final JSONStore store;

        ArrayImpl() {
            this(null);
        }

        ArrayImpl(JSONStore store) {
            this.store = store;
        }

        @Override
        protected final boolean checkIfSupportedStartsWith(int c) {
            // null
            return c == '[' || c == 'n';
        }

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return null;
        }

        Object deserializeArray(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
            int beginIndex = fromIndex + 1;
            char ch;

            Class<?> arrayCls = parameterizedType.getActualType();
            GenericParameterizedType<?> valueType = parameterizedType.getValueType();
            JSONTypeDeserializer valueDeserializer;
            Class<?> elementCls;
            if (valueType == null) {
                elementCls = arrayCls.getComponentType();
                valueType = GenericParameterizedType.actualType(elementCls);
                valueDeserializer = store.getTypeDeserializer(elementCls);
            } else {
                elementCls = valueType.getActualType();
                valueDeserializer = store.getTypeDeserializer(elementCls);
            }

            ArrayList<Object> collection = new ArrayList<Object>(5);
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = beginIndex; ; ++i) {
                // clear white space characters
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ']') {
                    if (!collection.isEmpty() && !parseContext.optionConfig.allowLastEndComma) {
                        String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                    }
                    parseContext.endIndex = i;
                    return CollectionUtils.toArray(collection, elementCls);
                }

                Object value = valueDeserializer.deserialize(charSource, buf, i, valueType, null, ']', parseContext);
                collection.add(value);
                i = parseContext.endIndex;
                while ((ch = buf[++i]) <= ' ') ;
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ',') {
                    continue;
                }
                if (ch == ']') {
                    parseContext.endIndex = i;
                    return CollectionUtils.toArray(collection, elementCls);
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected ',' or ']'");
            }
        }

        Object deserializeArray(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
            int beginIndex = fromIndex + 1;
            byte b;
            Class<?> arrayCls = parameterizedType.getActualType();
            GenericParameterizedType<?> valueType = parameterizedType.getValueType();

            Class<?> elementCls;
            JSONTypeDeserializer valueDeserializer;
            if (valueType == null) {
                elementCls = arrayCls.getComponentType();
                valueType = GenericParameterizedType.actualType(elementCls);
                valueDeserializer = store.getTypeDeserializer(elementCls);
            } else {
                elementCls = valueType.getActualType();
                valueDeserializer = store.getTypeDeserializer(elementCls);
            }
            ArrayList<Object> collection = new ArrayList<Object>(5);
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = beginIndex; ; ++i) {
                // clear white space characters
                while ((b = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ']') {
                    if (!collection.isEmpty() && !parseContext.optionConfig.allowLastEndComma) {
                        String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                    }
                    parseContext.endIndex = i;
                    return CollectionUtils.toArray(collection, elementCls);
                }

                Object value = valueDeserializer.deserialize(charSource, buf, i, valueType, null, JSONGeneral.END_ARRAY, parseContext);
                collection.add(value);
                i = parseContext.endIndex;
                while ((b = buf[++i]) <= ' ') ;
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ',') {
                    continue;
                }
                if (b == ']') {
                    parseContext.endIndex = i;
                    return CollectionUtils.toArray(collection, elementCls);
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected ',' or ']'");
            }
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            if (beginChar == '[') {
                try {
                    return deserializeArray(charSource, buf, fromIndex, parameterizedType, instance, parseContext.enter());
                } finally {
                    parseContext.leave();
                }
            } else if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            } else {
                if (parseContext.optionConfig.unMatchedEmptyAsNull && (beginChar == '"' || beginChar == '\'') && buf[fromIndex + 1] == beginChar) {
                    parseContext.endIndex = fromIndex + 1;
                    return null;
                }
                // not support or custom handle ?
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "', expected token '[' for collection type ");
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            if (beginByte == '[') {
                try {
                    return deserializeArray(charSource, buf, fromIndex, parameterizedType, instance, parseContext.enter());
                } finally {
                    parseContext.leave();
                }
            } else if (beginByte == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            } else {
                if (parseContext.optionConfig.unMatchedEmptyAsNull && (beginByte == '"' || beginByte == '\'') && buf[fromIndex + 1] == beginByte) {
                    parseContext.endIndex = fromIndex + 1;
                    return null;
                }
                char beginChar = (char) beginByte;
                // not support or custom handle ?
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "', expected token '[' for Collection Type ");
            }
        }

        static abstract class ArrayInstanceImpl extends ArrayImpl {
            ArrayInstanceImpl() {
                super(null);
            }

            public Object empty() {
                throw new UnsupportedOperationException();
            }

            public Object initArray(JSONParseContext parseContext) {
                throw new UnsupportedOperationException();
            }

            public int size(Object arr) {
                throw new UnsupportedOperationException();
            }

            public void setElementAt(Object arr, Object element, int index) {
                throw new UnsupportedOperationException();
            }

            public Object copyOf(Object value, int len) {
                throw new UnsupportedOperationException();
            }

            public Object subOf(Object value, int len) {
                return copyOf(value, len);
            }

            public JSONTypeDeserializer getValueDeserializer() {
                throw new UnsupportedOperationException();
            }

            @Override
            Object deserializeArray(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                int beginIndex = fromIndex + 1;
                char ch;
                Object arr = initArray(parseContext);
                int size = size(arr);
                int len = 0;
                boolean allowComment = parseContext.optionConfig.allowComment;
                for (int i = beginIndex; ; ++i) {
                    // clear white space characters
                    while ((ch = buf[i]) <= ' ') {
                        ++i;
                    }
                    if (allowComment) {
                        if (ch == '/') {
                            ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (ch == ']') {
                        if (len > 0 && !parseContext.optionConfig.allowLastEndComma) {
                            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                        }
                        parseContext.endIndex = i;
                        return len == 0 ? empty() : subOf(arr, len);
                    }

                    Object value = getValueDeserializer().deserialize(charSource, buf, i, null, null, ']', parseContext);
                    if (len >= size) {
                        arr = copyOf(arr, size = (size << 1));
                    }
                    setElementAt(arr, value, len++);
                    i = parseContext.endIndex;
                    while ((ch = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (ch == '/') {
                            ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (ch == ',') {
                        continue;
                    }
                    if (ch == ']') {
                        parseContext.endIndex = i;
                        return subOf(arr, len);
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected ',' or ']'");
                }
            }

            @Override
            Object deserializeArray(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                int beginIndex = fromIndex + 1;
                byte b;
                Object arr = initArray(parseContext);
                int size = size(arr);
                int len = 0;
                boolean allowComment = parseContext.optionConfig.allowComment;
                for (int i = beginIndex; ; ++i) {
                    // clear white space characters
                    while ((b = buf[i]) <= ' ') {
                        ++i;
                    }
                    if (allowComment) {
                        if (b == '/') {
                            b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (b == ']') {
                        if (len > 0 && !parseContext.optionConfig.allowLastEndComma) {
                            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                        }
                        parseContext.endIndex = i;
                        return len == 0 ? empty() : subOf(arr, len);
                    }

                    Object value = getValueDeserializer().deserialize(charSource, buf, i, null, null, JSONGeneral.END_ARRAY, parseContext);
                    if (len >= size) {
                        arr = copyOf(arr, size = (size << 1));
                    }
                    setElementAt(arr, value, len++);

                    i = parseContext.endIndex;
                    while ((b = buf[++i]) <= JSONGeneral.WHITE_SPACE) ;
                    if (allowComment) {
                        if (b == '/') {
                            b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (b == ',') {
                        continue;
                    }
                    if (b == JSONGeneral.END_ARRAY) {
                        parseContext.endIndex = i;
                        return subOf(arr, len);
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected ',' or ']'");
                }
            }
        }

        final static class StringArrayImpl extends ArrayInstanceImpl {
            final CharSequenceImpl stringDeserializer;

            StringArrayImpl(CharSequenceImpl charSequenceImpl) {
                this.stringDeserializer = charSequenceImpl;
            }

            @Override
            protected Object valueOf(String value, Class<?> actualType) {
                return new String[]{value};
            }

            @Override
            String[] deserializeArray(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                char c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_STRINGS;
                }

                boolean isComma;
                String v1 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v2 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v3 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v4 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v5 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String[] arr = parseContext.getContextStrings();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    String value = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, ']', parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return JSONMemoryHandle.copyStrings(arr, 0, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }

            @Override
            String[] deserializeArray(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                byte c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_STRINGS;
                }

                boolean isComma;
                String v1 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v2 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v3 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v4 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String v5 = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new String[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                String[] arr = parseContext.getContextStrings();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    String value = (String) stringDeserializer.deserialize(charSource, buf, i, null, null, JSONGeneral.END_ARRAY, parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return JSONMemoryHandle.copyStrings(arr, 0, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }
        }

        final static class DoubleArrayImpl extends ArrayInstanceImpl {
            @Override
            public Object empty() {
                return new Double[0];
            }

            @Override
            public Object initArray(JSONParseContext parseContext) {
                return new Double[10];
            }

            @Override
            public int size(Object arr) {
                return ((Double[]) arr).length;
            }

            @Override
            public void setElementAt(Object arr, Object element, int index) {
                Double[] value = (Double[]) arr;
                value[index] = (Double) element;
            }

            @Override
            public Object copyOf(Object arr, int len) {
                Double[] value = (Double[]) arr;
                return Arrays.copyOf(value, len);
            }

            @Override
            public JSONTypeDeserializer getValueDeserializer() {
                return NUMBER_DOUBLE;
            }
        }

        final static class PrimitiveDoubleArrayImpl extends ArrayImpl {
            @Override
            double[] deserializeArray(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                char c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_DOUBLES;
                }

                boolean isComma;
                double v1 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v2 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v3 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v4 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v5 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double[] arr = JSONGeneral.DOUBLE_ARRAY_TL.get();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    double value = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, ']', parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return JSONMemoryHandle.copyDoubles(arr, 0, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }

            @Override
            double[] deserializeArray(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                byte c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_DOUBLES;
                }

                boolean isComma;
                double v1 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v2 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v3 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v4 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double v5 = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new double[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                double[] arr = JSONGeneral.DOUBLE_ARRAY_TL.get();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    double value = (Double) NUMBER_DOUBLE.deserialize(charSource, buf, i, GenericParameterizedType.DoubleType, null, JSONGeneral.END_ARRAY, parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return JSONMemoryHandle.copyDoubles(arr, 0, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }
        }

        final static class LongArrayImpl extends ArrayInstanceImpl {
            @Override
            public Object empty() {
                return new Long[0];
            }

            @Override
            public Object initArray(JSONParseContext parseContext) {
                return new Long[10];
            }

            @Override
            public int size(Object arr) {
                return ((Long[]) arr).length;
            }

            @Override
            public void setElementAt(Object arr, Object element, int index) {
                Long[] value = (Long[]) arr;
                value[index] = (Long) element;
            }

            @Override
            public Object copyOf(Object arr, int len) {
                Long[] value = (Long[]) arr;
                return Arrays.copyOf(value, len);
            }

            @Override
            public JSONTypeDeserializer getValueDeserializer() {
                return NUMBER_LONG;
            }
        }

        final static class PrimitiveLongArrayImpl extends ArrayImpl {

            @Override
            long[] deserializeArray(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                char c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_LONGS;
                }

                boolean isComma;
                long v1 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v2 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v3 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v4 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v5 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long[] arr = JSONGeneral.LONG_ARRAY_TL.get();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    long value = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, ']', parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return JSONMemoryHandle.copyLongs(arr, 0, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }

            @Override
            long[] deserializeArray(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                byte c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_LONGS;
                }

                boolean isComma;
                long v1 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v2 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v3 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v4 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long v5 = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new long[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                long[] arr = JSONGeneral.LONG_ARRAY_TL.get();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    long value = (Long) NUMBER_LONG.deserialize(charSource, buf, i, GenericParameterizedType.LongType, null, JSONGeneral.END_ARRAY, parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return JSONMemoryHandle.copyLongs(arr, 0, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }
        }

        final static class FloatArrayImpl extends ArrayInstanceImpl {
            @Override
            public Object empty() {
                return new Float[0];
            }

            @Override
            public Object initArray(JSONParseContext parseContext) {
                return new Float[10];
            }

            @Override
            public int size(Object arr) {
                return ((Float[]) arr).length;
            }

            @Override
            public void setElementAt(Object arr, Object element, int index) {
                Float[] value = (Float[]) arr;
                value[index] = (Float) element;
            }

            @Override
            public Object copyOf(Object arr, int len) {
                Float[] value = (Float[]) arr;
                return Arrays.copyOf(value, len);
            }

            @Override
            public JSONTypeDeserializer getValueDeserializer() {
                return NUMBER_FLOAT;
            }
        }

        final static class PrimitiveFloatArrayImpl extends ArrayInstanceImpl {
            @Override
            public Object empty() {
                return new float[0];
            }

            @Override
            public Object initArray(JSONParseContext parseContext) {
                return new float[10];
            }

            @Override
            public int size(Object arr) {
                return ((float[]) arr).length;
            }

            @Override
            public void setElementAt(Object arr, Object element, int index) {
                float[] value = (float[]) arr;
                value[index] = (Float) element;
            }

            @Override
            public Object copyOf(Object arr, int len) {
                float[] value = (float[]) arr;
                return Arrays.copyOf(value, len);
            }

            @Override
            public JSONTypeDeserializer getValueDeserializer() {
                return NUMBER_FLOAT;
            }
        }

        final static class IntArrayImpl extends ArrayInstanceImpl {
            @Override
            public Object empty() {
                return new Integer[0];
            }

            @Override
            public Object initArray(JSONParseContext parseContext) {
                return new Integer[10];
            }

            @Override
            public int size(Object arr) {
                return ((Integer[]) arr).length;
            }

            @Override
            public void setElementAt(Object arr, Object element, int index) {
                Integer[] value = (Integer[]) arr;
                value[index] = (Integer) element;
            }

            @Override
            public Object copyOf(Object arr, int len) {
                Integer[] value = (Integer[]) arr;
                return Arrays.copyOf(value, len);
            }

            Integer[] deserialize(char[] chars, int offset, JSONParseContext parseContext) {
                try {
                    return (Integer[]) deserializeArray(null, chars, offset, null, null, parseContext);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public JSONTypeDeserializer getValueDeserializer() {
                return NUMBER_INTEGER;
            }
        }

        final static class PrimitiveIntArrayImpl extends ArrayImpl {
            @Override
            int[] deserializeArray(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                char c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_INTS;
                }

                boolean isComma;
                int v1 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v2 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v3 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v4 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v5 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, ']', parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int[] arr = JSONGeneral.INT_ARRAY_TL.get();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    int value = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, ']', parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return Arrays.copyOf(arr, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }

            @Override
            int[] deserializeArray(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);
                byte c;

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return JSONGeneral.EMPTY_INTS;
                }

                boolean isComma;
                int v1 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v2 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v3 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2, v3};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v4 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2, v3, v4};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int v5 = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, JSONGeneral.END_ARRAY, parseContext);
                c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                    parseContext.endIndex = i;
                    return new int[]{v1, v2, v3, v4, v5};
                }
                if (!isComma) {
                    JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                }

                int[] arr = JSONGeneral.INT_ARRAY_TL.get();
                arr[0] = v1;
                arr[1] = v2;
                arr[2] = v3;
                arr[3] = v4;
                arr[4] = v5;
                int size = arr.length, len = 5;
                for (; ; ) {
                    int value = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, i, GenericParameterizedType.IntType, null, JSONGeneral.END_ARRAY, parseContext);
                    if (len >= size) {
                        arr = Arrays.copyOf(arr, size = (size << 1));
                    }
                    arr[len++] = value;
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return Arrays.copyOf(arr, len);
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }
        }

        final static class ByteArrayImpl extends ArrayInstanceImpl {
            @Override
            public Object empty() {
                return new Byte[0];
            }

            @Override
            public Object initArray(JSONParseContext parseContext) {
                return new Byte[10];
            }

            @Override
            public int size(Object arr) {
                return ((Byte[]) arr).length;
            }

            @Override
            public void setElementAt(Object arr, Object element, int index) {
                Byte[] value = (Byte[]) arr;
                value[index] = (Byte) element;
            }

            @Override
            public Object copyOf(Object arr, int len) {
                Byte[] value = (Byte[]) arr;
                return Arrays.copyOf(value, len);
            }

            @Override
            public JSONTypeDeserializer getValueDeserializer() {
                return NUMBER_BYTE;
            }
        }
    }

    // 9、集合
    static class CollectionImpl extends JSONTypeDeserializer {
        final JSONStore store;

        public CollectionImpl(JSONStore store) {
            this.store = store;
        }

        @Override
        protected final boolean checkIfSupportedStartsWith(int c) {
            // null
            return c == '[' || c == 'n';
        }

        @Override
        boolean validate(CharSource charSource, char[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
            int beginIndex = fromIndex + 1;
            char ch;
            int size = 0;
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = beginIndex; i < toIndex; ++i) {
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ']') {
                    if (size > 0 && !parseContext.optionConfig.allowLastEndComma) {
                        return false;
                    }
                    parseContext.endIndex = i;
                    return true;
                }
                ++size;
                boolean validate = ANY.validate(charSource, buf, i, toIndex, ']', parseContext);
                if (!validate) {
                    return false;
                }
                i = parseContext.endIndex;
                while ((ch = buf[++i]) <= ' ') ;
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ',') {
                    continue;
                }
                if (ch == ']') {
                    parseContext.endIndex = i;
                    parseContext.setElementSize(size);
                    return true;
                }
                return false;
            }
            return false;
        }

        @Override
        boolean validate(CharSource charSource, byte[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
            int beginIndex = fromIndex + 1;
            byte ch;
            int size = 0;
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = beginIndex; i < toIndex; ++i) {
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ']') {
                    if (size > 0 && !parseContext.optionConfig.allowLastEndComma) {
                        return false;
                    }
                    parseContext.endIndex = i;
                    return true;
                }
                ++size;
                boolean validate = ANY.validate(charSource, buf, i, toIndex, (byte) ']', parseContext);
                if (!validate) {
                    return false;
                }
                i = parseContext.endIndex;
                while ((ch = buf[++i]) <= ' ') ;
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ',') {
                    continue;
                }
                if (ch == ']') {
                    parseContext.endIndex = i;
                    parseContext.setElementSize(size);
                    return true;
                }
                return false;
            }
            return false;
        }

        void skip(CharSource charSource, char[] buf, int fromIndex, JSONParseContext parseContext) throws Exception {
            int beginIndex = fromIndex + 1;
            char ch;
            int size = 0;
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = beginIndex; ; ++i) {
                // clear white space characters
                if ((ch = buf[i]) <= ' ') {
                    ch = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ']') {
                    if (size > 0 && !parseContext.optionConfig.allowLastEndComma) {
                        String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                    }
                    parseContext.endIndex = i;
                    parseContext.setElementSize(size);
                    return;
                }
                ++size;
                ANY.skip(charSource, buf, i, ']', parseContext);
                i = parseContext.endIndex;
                if ((ch = buf[++i]) <= ' ') {
                    ch = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ',') {
                    continue;
                }
                if (ch == ']') {
                    parseContext.endIndex = i;
                    parseContext.setElementSize(size);
                    return;
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected ',' or ']'");
            }
        }

        void skip(CharSource charSource, byte[] buf, int fromIndex, JSONParseContext parseContext) throws Exception {
            int beginIndex = fromIndex + 1;
            byte b;
            int size = 0;
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = beginIndex; ; ++i) {
                // clear white space characters
                if ((b = buf[i]) <= ' ') {
                    b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ']') {
                    if (size > 0 && !parseContext.optionConfig.allowLastEndComma) {
                        String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                    }
                    parseContext.endIndex = i;
                    parseContext.setElementSize(size);
                    return;
                }
                ++size;
                ANY.skip(charSource, buf, i, JSONGeneral.END_ARRAY, parseContext);
                i = parseContext.endIndex;
                if ((b = buf[++i]) <= ' ') {
                    b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ',') {
                    continue;
                }
                if (b == ']') {
                    parseContext.endIndex = i;
                    parseContext.setElementSize(size);
                    return;
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected ',' or ']'");
            }
            // throw new JSONException("Syntax error, cannot find closing symbol ']' matching '['");
        }

        protected Collection<?> createCollection(GenericParameterizedType<?> parameterizedType) throws Exception {
            Class<?> collectionCls = parameterizedType.getActualType();
            if (collectionCls == null || collectionCls == List.class || collectionCls == ArrayList.class) {
                return new ArrayList<Object>(5);
            } else {
                return JSONGeneral.createCollectionInstance(collectionCls);
            }
        }

        protected JSONTypeDeserializer getValueDeserializer(GenericParameterizedType<?> valueGenType) {
            // JSONStore store = this.store == null ? JSONStore.INSTANCE : this.store;
            return store.getTypeDeserializer(valueGenType.getActualType());
        }

        Collection<?> deserializeCollection(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
            Collection collection;
            if (instance != null) {
                collection = (Collection<?>) instance;
            } else {
                collection = createCollection(parameterizedType);
            }
            GenericParameterizedType<?> valueGenType = parameterizedType.getValueType();
            if (valueGenType == null) {
                valueGenType = GenericParameterizedType.AnyType;
            }
            JSONTypeDeserializer valueDeserializer = getValueDeserializer(valueGenType);
            final boolean allowComment = parseContext.optionConfig.allowComment;
            int beginIndex = fromIndex + 1;
            char ch;
            for (int i = beginIndex; /*i < toIndex*/ ; ++i) {
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ']') {
                    if (!collection.isEmpty() && !parseContext.optionConfig.allowLastEndComma) {
                        String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                    }
                    parseContext.endIndex = i;
                    return collection;
                }

                Object value = valueDeserializer.deserialize(charSource, buf, i, valueGenType, null, ']', parseContext);
                collection.add(value);
                i = parseContext.endIndex;
                while ((ch = buf[++i]) <= ' ') ;
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ',') {
                    continue;
                }
                if (ch == ']') {
                    parseContext.endIndex = i;
                    return collection;
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected ',' or ']'");
            }
        }

        Collection<?> deserializeCollection(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {

            Collection collection;
            if (instance != null) {
                collection = (Collection<?>) instance;
            } else {
                collection = createCollection(parameterizedType);
            }
            GenericParameterizedType<?> valueGenType = parameterizedType.getValueType();
            if (valueGenType == null) {
                valueGenType = GenericParameterizedType.AnyType;
            }
            JSONTypeDeserializer valueDeserializer = getValueDeserializer(valueGenType);
            final boolean allowComment = parseContext.optionConfig.allowComment;
            int beginIndex = fromIndex + 1;
            byte b;
            for (int i = beginIndex; /*i < toIndex*/ ; ++i) {
                while ((b = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ']') {
                    if (!collection.isEmpty() && !parseContext.optionConfig.allowLastEndComma) {
                        String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                        throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol ']' is not allowed here.");
                    }
                    parseContext.endIndex = i;
                    return collection;
                }
                Object value = valueDeserializer.deserialize(charSource, buf, i, valueGenType, null, JSONGeneral.END_ARRAY, parseContext);
                collection.add(value);
                i = parseContext.endIndex;
                while ((b = buf[++i]) <= ' ') ;
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ',') {
                    continue;
                }
                if (b == ']') {
                    parseContext.endIndex = i;
                    return collection;
                }
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected ',' or ']'");
            }
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            if (beginChar == '[') {
                try {
                    return deserializeCollection(charSource, buf, fromIndex, parameterizedType, instance, parseContext.enter());
                } finally {
                    parseContext.leave();
                }
            } else if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            } else {
                if (parseContext.optionConfig.unMatchedEmptyAsNull && (beginChar == '"' || beginChar == '\'') && buf[fromIndex + 1] == beginChar) {
                    parseContext.endIndex = fromIndex + 1;
                    return null;
                }
                // not support or custom handle ?
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', expected token character '[', but found '" + beginChar + "' for Collection Type ");
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            if (beginByte == '[') {
                try {
                    return deserializeCollection(charSource, buf, fromIndex, parameterizedType, instance, parseContext.enter());
                } finally {
                    parseContext.leave();
                }
            }
            if (beginByte == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            }
            if (parseContext.optionConfig.unMatchedEmptyAsNull && (beginByte == JSONGeneral.DOUBLE_QUOTATION || beginByte == '\'') && buf[fromIndex + 1] == beginByte) {
                parseContext.endIndex = fromIndex + 1;
                return null;
            }
            // not support or custom handle ?
            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
            throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', expected token character '[', but found '" + (char) beginByte + "' for Collection Type ");
        }

        static class CollectionInstanceImpl extends CollectionImpl {

            protected final GenericParameterizedType<?> parameterizedType;
            protected final GenericParameterizedType<?> valueType;
            protected final JSONTypeDeserializer valueDeserializer;
            private final Class<? extends Collection> constructionClass;

            CollectionInstanceImpl(final JSONStore store, GenericParameterizedType<?> genericParameterizedType) {
                super(store);
                this.parameterizedType = genericParameterizedType;
                this.valueType = genericParameterizedType.getValueType();
                this.valueDeserializer = valueType == null ? ANY : store.getTypeDeserializer(valueType.getActualType());
                this.constructionClass = (Class<? extends Collection>) genericParameterizedType.getActualType();
            }

            @Override
            protected Collection<?> createCollection(GenericParameterizedType<?> parameterizedType) throws Exception {
                try {
                    Class<?> targetClass = constructionClass;
                    if (targetClass.isInterface() || Modifier.isAbstract(targetClass.getModifiers())) {
                        JSONImplInstCreator implInstCreator = JSONGeneral.getJSONImplInstCreator(targetClass);
                        if (implInstCreator != null) {
                            return (Collection) implInstCreator.create(parameterizedType);
                        } else {
                            throw new JSONException("create instance error for " + targetClass);
                        }
                    } else {
                        return (Collection) UnsafeHelper.newInstance(targetClass);
                    }
                } catch (Throwable throwable) {
                    throw new JSONException("create instance error for " + parameterizedType.getActualType());
                }
            }

            @Override
            protected JSONTypeDeserializer getValueDeserializer(GenericParameterizedType<?> valueGenType) {
                return valueDeserializer;
            }
        }

        // arraylist实现
        final static class ArrayListImpl extends CollectionInstanceImpl {
            ArrayListImpl(JSONStore store, GenericParameterizedType<?> genericParameterizedType) {
                super(store, genericParameterizedType);
            }

            ArrayList<?> deserializeCollection(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                char c;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return new ArrayList<Object>();
                }

                boolean isComma;
                final ArrayList<Object> collection = new ArrayList<Object>(16); // ofArrayList(16, v1, v2, v3);

                for (; ; ) {
                    collection.add(valueDeserializer.deserialize(charSource, buf, i, valueType, null, ']', parseContext));
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return collection;
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }

            ArrayList<Object> deserializeCollection(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
                final boolean allowComment = parseContext.optionConfig.allowComment, allowLastEndComma = parseContext.optionConfig.allowLastEndComma;
                byte c;
                int i = skipWhiteSpacesOrComment(buf, fromIndex, allowComment, parseContext);

                c = buf[i];
                if (c == ']') {
                    parseContext.endIndex = i;
                    return new ArrayList<Object>();
                }

                boolean isComma;
                final ArrayList<Object> collection = new ArrayList<Object>(16);
                for (; ; ) {
                    collection.add(valueDeserializer.deserialize(charSource, buf, i, valueType, null, JSONGeneral.END_ARRAY, parseContext));
                    c = buf[i = skipWhiteSpacesOrComment(buf, parseContext.endIndex, allowComment, parseContext)];
                    if (c == JSONGeneral.END_ARRAY || ((isComma = c == JSONGeneral.COMMA) && (buf[i = skipWhiteSpacesOrComment(buf, i, allowComment, parseContext)] == JSONGeneral.END_ARRAY) && allowLastEndComma)) {
                        parseContext.endIndex = i;
                        return collection;
                    }
                    if (!isComma) {
                        JSONGeneral.throwUnexpectedException(buf, i, c, ',', ']');
                    }
                }
            }
        }

        // hashset实现
        final static class HashSetImpl extends CollectionInstanceImpl {
            HashSetImpl(JSONStore store, GenericParameterizedType<?> genericParameterizedType) {
                super(store, genericParameterizedType);
            }

            @Override
            protected Collection<?> createCollection(GenericParameterizedType<?> parameterizedType) throws Exception {
                return new HashSet<Object>(5);
            }
        }
    }

    // 10、Map
    static class MapImpl extends JSONTypeDeserializer {

        final JSONStore store;

        MapImpl(JSONStore store) {
            this.store = store;
        }

        @Override
        protected final boolean checkIfSupportedStartsWith(int c) {
            // null
            return c == '{' || c == 'n';
        }

        public static MapImpl hashtable(JSONStore store) {
            return new MapImpl(store) {
                @Override
                Map createMap(GenericParameterizedType<?> parameterizedType) {
                    return new Hashtable();
                }
            };
        }

        @Override
        boolean validate(CharSource charSource, char[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
            boolean empty = true;
            char ch;
            final boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = fromIndex + 1; i < toIndex; ++i) {
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == '"') {
                    CHAR_SEQUENCE.skip(charSource, buf, i, ch, parseContext);
                    i = parseContext.endIndex + 1;
                    empty = false;
                } else {
                    if (ch == '}') {
                        if (!empty && !parseContext.optionConfig.allowLastEndComma) {
                            return false;
                        }
                        parseContext.endIndex = i;
                        return true;
                    }
                    if (ch == '\'') {
                        if (parseContext.optionConfig.allowSingleQuotes) {
                            CHAR_SEQUENCE.skip(charSource, buf, i, ch, parseContext);
                            i = parseContext.endIndex + 1;
                            empty = false;
                        } else {
                            return false;
                        }
                    } else {
                        if (parseContext.optionConfig.allowUnquotedFieldNames) {
                            while (i + 1 < toIndex && buf[++i] != ':') ;
                            empty = false;
                        } else {
                            return false;
                        }
                    }
                }
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ':') {
                    while ((ch = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (ch == '/') {
                            i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext);
                        }
                    }
                    boolean result = ANY.validate(charSource, buf, i, toIndex, '}', parseContext);
                    if (!result) {
                        return false;
                    }
                    i = parseContext.endIndex;
                    while ((ch = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (ch == '/') {
                            ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (ch == ',') {
                        continue;
                    }
                    if (ch == '}') {
                        parseContext.endIndex = i;
                        return true;
                    }
                    return false;
                } else {
                    return false;
                }
            }
            return false;
        }

        @Override
        boolean validate(CharSource charSource, byte[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
            boolean empty = true;
            byte ch;
            final boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = fromIndex + 1; i < toIndex; ++i) {
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == '"') {
                    CHAR_SEQUENCE.skip(charSource, buf, i, ch, parseContext);
                    i = parseContext.endIndex + 1;
                    empty = false;
                } else {
                    if (ch == '}') {
                        if (!empty && !parseContext.optionConfig.allowLastEndComma) {
                            return false;
                        }
                        parseContext.endIndex = i;
                        return true;
                    }
                    if (ch == '\'') {
                        if (parseContext.optionConfig.allowSingleQuotes) {
                            CHAR_SEQUENCE.skip(charSource, buf, i, ch, parseContext);
                            i = parseContext.endIndex + 1;
                            empty = false;
                        } else {
                            return false;
                        }
                    } else {
                        if (parseContext.optionConfig.allowUnquotedFieldNames) {
                            while (i + 1 < toIndex && buf[++i] != ':') ;
                            empty = false;
                        } else {
                            return false;
                        }
                    }
                }
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ':') {
                    while ((ch = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (ch == '/') {
                            i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext);
                        }
                    }
                    boolean result = ANY.validate(charSource, buf, i, toIndex, (byte) '}', parseContext);
                    if (!result) {
                        return false;
                    }
                    i = parseContext.endIndex;
                    while ((ch = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (ch == '/') {
                            ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (ch == ',') {
                        continue;
                    }
                    if (ch == '}') {
                        parseContext.endIndex = i;
                        return true;
                    }
                    return false;
                } else {
                    return false;
                }
            }
            return false;
        }

        void skip(CharSource charSource, char[] buf, int fromIndex, JSONParseContext parseContext) throws Exception {
            boolean empty = true;
            char ch;
            final boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = fromIndex + 1; ; ++i) {
                if ((ch = buf[i]) <= ' ') {
                    ch = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == '"') {
                    CHAR_SEQUENCE.skip(charSource, buf, i, '"', parseContext);
                    i = parseContext.endIndex + 1;
                    empty = false;
                } else {
                    if (ch == '}') {
                        if (!empty && !parseContext.optionConfig.allowLastEndComma) {
                            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol '}' is not allowed here.");
                        }
                        parseContext.endIndex = i;
                        return;
                    }
                    if (ch == '\'') {
                        if (parseContext.optionConfig.allowSingleQuotes) {
                            CHAR_SEQUENCE.skip(charSource, buf, i, '\'', parseContext);
                            i = parseContext.endIndex + 1;
                            empty = false;
                        } else {
                            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the single quote symbol ' is not allowed here.");
                        }
                    } else {
                        if (parseContext.optionConfig.allowUnquotedFieldNames) {
                            while (buf[++i] != ':') ;
                            empty = false;
                        }
                    }
                }
                if ((ch = buf[i]) <= ' ') {
                    ch = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ':') {
                    if ((ch = buf[++i]) <= ' ') {
                        ch = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                    }
                    if (allowComment) {
                        if (ch == '/') {
                            i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext);
                        }
                    }
                    ANY.skip(charSource, buf, i, '}', parseContext);
                    i = parseContext.endIndex;
                    if ((ch = buf[++i]) <= ' ') {
                        ch = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                    }
                    if (allowComment) {
                        if (ch == '/') {
                            ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (ch == ',') {
                        continue;
                    }
                    if (ch == '}') {
                        parseContext.endIndex = i;
                        return;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected ',' or '}'");
                } else {
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', token ':' is expected.");
                }
            }
        }

        void skip(CharSource charSource, byte[] buf, int fromIndex, JSONParseContext parseContext) throws Exception {
            boolean empty = true;
            byte b;
            final boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = fromIndex + 1; ; ++i) {
                if ((b = buf[i]) <= ' ') {
                    b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == '"') {
                    CHAR_SEQUENCE.skip(charSource, buf, i, b, parseContext);
                    i = parseContext.endIndex + 1;
                    empty = false;
                } else {
                    if (b == '}') {
                        if (!empty && !parseContext.optionConfig.allowLastEndComma) {
                            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the closing symbol '}' is not allowed here.");
                        }
                        parseContext.endIndex = i;
                        return;
                    }
                    if (b == '\'') {
                        if (parseContext.optionConfig.allowSingleQuotes) {
                            CHAR_SEQUENCE.skip(charSource, buf, i, b, parseContext);
                            i = parseContext.endIndex + 1;
                            empty = false;
                        } else {
                            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                            throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "' the single quote symbol ' is not allowed here.");
                        }
                    } else {
                        if (parseContext.optionConfig.allowUnquotedFieldNames) {
                            // :
                            while (buf[++i] != ':') ;
                            empty = false;
                        }
                    }
                }
                if ((b = buf[i]) <= ' ') {
                    b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                }
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ':') {
                    if ((b = buf[++i]) <= ' ') {
                        b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                    }
                    if (allowComment) {
                        if (b == '/') {
                            i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext);
                        }
                    }
                    ANY.skip(charSource, buf, i, JSONGeneral.END_OBJECT, parseContext);
                    i = parseContext.endIndex;
                    if ((b = buf[++i]) <= ' ') {
                        b = buf[i = JSONGeneral.skipWhiteSpaces(buf, i + 1)];
                    }
                    if (allowComment) {
                        if (b == '/') {
                            b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (b == ',') {
                        continue;
                    }
                    if (b == '}') {
                        parseContext.endIndex = i;
                        return;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected ',' or '}'");
                } else {
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', token ':' is expected.");
                }
            }
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            if (beginChar == '{') {
                try {
                    return deserializeMap(charSource, buf, fromIndex, parameterizedType, instance, parseContext.enter());
                } finally {
                    parseContext.leave();
                }
            }
            if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            }
            if (parseContext.optionConfig.unMatchedEmptyAsNull && beginChar == '"' && buf[fromIndex + 1] == '"') {
                parseContext.endIndex = fromIndex + 1;
                return null;
            }
            // not support or custom handle ?
            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
            throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "' for Map Type, expected '{' ");
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            char beginChar = (char) beginByte;
            if (beginChar == '{') {
                try {
                    return deserializeMap(charSource, buf, fromIndex, parameterizedType, instance, parseContext.enter());
                } finally {
                    parseContext.leave();
                }
            }
            if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            }
            if (parseContext.optionConfig.unMatchedEmptyAsNull && beginChar == '"' && buf[fromIndex + 1] == '"') {
                parseContext.endIndex = fromIndex + 1;
                return null;
            }
            // not support or custom handle ?
            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
            throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "' for Map Type, expected '{' ");
        }


        protected static Object mapKeyToType(Serializable mapKey, Class<?> keyType) {
            if (mapKey == null || keyType == null || keyType == String.class || keyType == CharSequence.class) {
                return mapKey;
            }
            Object key = ObjectUtils.toType(mapKey, keyType);
            if (key == null) {
                throw new UnsupportedOperationException("not supported type '" + keyType + "' as map key ");
            }
            return key;
        }

        Map<Object, Object> createMap(GenericParameterizedType<?> parameterizedType) {
            return JSONGeneral.createMapInstance(parameterizedType);
        }

        GenericParameterizedType<?> getValueType(GenericParameterizedType<?> parameterizedType) {
            return parameterizedType.getValueType();
        }

        JSONTypeDeserializer getValueDeserializer(GenericParameterizedType<?> parameterizedType) {
            GenericParameterizedType<?> valueType = parameterizedType.getValueType();
            return valueType == null ? ANY : store.getTypeDeserializer(valueType.getActualType());
        }

        Object deserializeMap(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object obj, JSONParseContext parseContext) throws Exception {
            Map<Object, Object> instance;
            if (obj != null) {
                instance = (Map) obj;
            } else {
                instance = createMap(parameterizedType);
            }
            int toIndex = buf.length;
            boolean empty = true;
            char ch;
            boolean disableCacheMapKey = parseContext.optionConfig.disableCacheMapKey;
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = fromIndex + 1; ; ++i) {
                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }

                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }

                int fieldKeyFrom = i;
                Serializable mapKey;
                Object key;

                if (ch == '"') {
                    mapKey = disableCacheMapKey ? (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, i, '"', GenericParameterizedType.StringType, parseContext) : JSONDefaultParser.parseMapKeyByCache(buf, i, '"', parseContext);
                    i = parseContext.endIndex;
                    empty = false;
                    ++i;
                } else {
                    if (ch == '}') {
                        if (!empty && !parseContext.optionConfig.allowLastEndComma) {
                            throw new JSONException("Syntax error, at pos " + i + ", the closing symbol '}' is not allowed here.");
                        }
                        parseContext.endIndex = i;
                        return instance;
                    }
                    if (ch == '\'') {
                        if (parseContext.optionConfig.allowSingleQuotes) {
                            while (i + 1 < toIndex && (buf[++i] != '\'' || buf[i - 1] == '\\')) ;
                            empty = false;
                            ++i;
                            mapKey = JSONGeneral.parseKeyOfMap(buf, fieldKeyFrom, i, false);
                        } else {
                            throw new JSONException("Syntax error, at pos " + i + ", the single quote symbol ' is not allowed here.");
                        }
                    } else {
                        if (parseContext.optionConfig.allowUnquotedFieldNames) {
                            while (i + 1 < toIndex && buf[++i] != ':') ;
                            empty = false;
                            mapKey = JSONGeneral.parseKeyOfMap(buf, fieldKeyFrom, i, true);
                        } else {
                            if (!parseContext.optionConfig.compatibleMode) {
                                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected '\"' or use option ReadOption.AllowUnquotedFieldNames");
                            }
                            int j = i;
                            boolean isNullKey = false;
                            mapKey = null;
                            if (ch == 'n' && buf[++i] == 'u' && buf[++i] == 'l' && buf[++i] == 'l') {
                                isNullKey = true;
                                ++i;
                            }
                            if (!isNullKey) {
                                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, j);
                                throw new JSONException("Syntax error, at pos " + j + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected '\"' or use option ReadOption.AllowUnquotedFieldNames");
                            }
                        }
                    }
                }

                while ((ch = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (ch == '/') {
                        ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (ch == ':') {
                    Class mapKeyClass = parameterizedType == null ? null : parameterizedType.getMapKeyClass();
                    key = mapKeyToType(mapKey, mapKeyClass);  // parseKeyOfMap(fieldKeyFrom, fieldKeyTo, buf, mapKeyClass, isUnquotedFieldName, parseContext);

                    while ((ch = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (ch == '/') {
                            ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    JSONTypeDeserializer valueDeserializer = getValueDeserializer(parameterizedType);
                    Object value = valueDeserializer.deserialize(charSource, buf, i, getValueType(parameterizedType), null, '}', parseContext);
                    instance.put(key, value);
                    i = parseContext.endIndex;
                    while ((ch = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (ch == '/') {
                            ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (ch == ',') {
                        continue;
                    }
                    if (ch == '}') {
                        parseContext.endIndex = i;
                        return instance;
                    }

                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected ',' or '}'");
                } else {
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', token ':' is expected.");
                }
            }
        }

        Object deserializeMap(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object obj, JSONParseContext parseContext) throws Exception {

            Map instance;
            if (obj != null) {
                instance = (Map) obj;
            } else {
                instance = JSONGeneral.createMapInstance(parameterizedType);
            }
            int toIndex = buf.length;
            boolean empty = true;
            byte b;
            boolean disableCacheMapKey = parseContext.optionConfig.disableCacheMapKey;
            boolean allowComment = parseContext.optionConfig.allowComment;
            for (int i = fromIndex + 1; ; ++i) {
                while ((b = buf[i]) <= ' ') {
                    ++i;
                }

                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }

                int fieldKeyFrom = i;
                Serializable mapKey;
                Object key;

                if (b == '"') {
                    mapKey = disableCacheMapKey ? parseMapKey(buf, i, '"', parseContext) : parseMapKeyByCache(buf, i, '"', parseContext);
                    i = parseContext.endIndex;
                    empty = false;
                    ++i;
                } else {
                    if (b == '}') {
                        if (!empty && !parseContext.optionConfig.allowLastEndComma) {
                            throw new JSONException("Syntax error, at pos " + i + ", the closing symbol '}' is not allowed here.");
                        }
                        parseContext.endIndex = i;
                        return instance;
                    }
                    if (b == '\'') {
                        if (parseContext.optionConfig.allowSingleQuotes) {
                            while (i + 1 < toIndex && (buf[++i] != '\'' || buf[i - 1] == '\\')) ;
                            empty = false;
                            ++i;
                            mapKey = JSONGeneral.parseKeyOfMap(buf, fieldKeyFrom, i, false);
                        } else {
                            throw new JSONException("Syntax error, at pos " + i + ", the single quote symbol ' is not allowed here.");
                        }
                    } else {
                        if (parseContext.optionConfig.allowUnquotedFieldNames) {
                            while (i + 1 < toIndex && buf[++i] != ':') ;
                            empty = false;
                            mapKey = JSONGeneral.parseKeyOfMap(buf, fieldKeyFrom, i, true);
                        } else {
                            if (!parseContext.optionConfig.compatibleMode) {
                                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected '\"' or use option ReadOption.AllowUnquotedFieldNames");
                            }
                            int j = i;
                            boolean isNullKey = false;
                            mapKey = null;
                            if (b == 'n' && buf[++i] == 'u' && buf[++i] == 'l' && buf[++i] == 'l') {
                                isNullKey = true;
                                ++i;
                            }
                            if (!isNullKey) {
                                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, j);
                                throw new JSONException("Syntax error, at pos " + j + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected '\"' or use option ReadOption.AllowUnquotedFieldNames");
                            }
                        }
                    }
                }

                while ((b = buf[i]) <= ' ') {
                    ++i;
                }
                if (allowComment) {
                    if (b == '/') {
                        b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                    }
                }
                if (b == ':') {
                    Class<?> mapKeyClass = parameterizedType == null ? null : parameterizedType.getMapKeyClass();
                    key = mapKeyToType(mapKey, mapKeyClass);  // parseKeyOfMap(fieldKeyFrom, fieldKeyTo, buf, mapKeyClass, isUnquotedFieldName, parseContext);

                    while ((b = buf[++i]) <= ' ') ;
                    if (allowComment) {
                        if (b == '/') {
                            i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext);
                        }
                    }

                    Object value = getValueDeserializer(parameterizedType).deserialize(charSource, buf, i, getValueType(parameterizedType), null, JSONGeneral.END_OBJECT, parseContext);
                    instance.put(key, value);
                    i = parseContext.endIndex;
                    while ((b = buf[++i]) <= JSONGeneral.WHITE_SPACE) ;
                    if (allowComment) {
                        if (b == '/') {
                            b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                        }
                    }
                    if (b == ',') {
                        continue;
                    }
                    if (b == '}') {
                        parseContext.endIndex = i;
                        return instance;
                    }

                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected ',' or '}'");
                } else {
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                    throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', token ':' is expected.");
                }
            }
        }

    }

    final static class MapInstanceImpl extends MapImpl {
        final GenericParameterizedType<?> genericParameterizedType;
        final GenericParameterizedType<?> valueParameterizedType;
        JSONTypeDeserializer valueDeserializer;

        GenericParameterizedType<?> getValueType(GenericParameterizedType<?> parameterizedType) {
            return valueParameterizedType;
        }

        @Override
        protected <T> GenericParameterizedType<?> getGenericParameterizedType(Class<T> actualType) {
            return genericParameterizedType;
        }

        protected JSONTypeDeserializer getValueDeserializer(GenericParameterizedType<?> valueGenType) {
            if (valueDeserializer == null) {
                valueDeserializer = valueParameterizedType == null ? ANY : store.getTypeDeserializer(valueParameterizedType.getActualType());
            }
            return valueDeserializer;
        }

        public MapInstanceImpl(JSONStore store, GenericParameterizedType<?> genericParameterizedType) {
            super(store);
            this.genericParameterizedType = genericParameterizedType;
            this.valueParameterizedType = genericParameterizedType.getValueType();
        }
    }

    // 11、对象
    final static class ObjectImpl extends JSONTypeDeserializer {
        final JSONStore store;

        ObjectImpl(JSONStore store) {
            this.store = store;
        }

        Object deserializeObject(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> genericParameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
            Class<?> clazz = genericParameterizedType.getActualType();
            JSONPojoDeserializer pojoDeserializer = (JSONPojoDeserializer) store.createObjectDeserializer(clazz);
            return pojoDeserializer.deserializePojo(charSource, buf, fromIndex, genericParameterizedType, instance, parseContext);
        }

        Object deserializeObject(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> genericParameterizedType, Object instance, JSONParseContext parseContext) throws Exception {
            Class<?> clazz = genericParameterizedType.getActualType();
            JSONPojoDeserializer pojoDeserializer = (JSONPojoDeserializer) store.createObjectDeserializer(clazz);
            return pojoDeserializer.deserializePojo(charSource, buf, fromIndex, genericParameterizedType, instance, parseContext);
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> genericParameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            switch (beginChar) {
                case '{':
                    return deserializeObject(charSource, buf, fromIndex, genericParameterizedType, instance, parseContext);
                case 'n':
                    return parseNull(buf, fromIndex, parseContext);
                default: {
                    if (parseContext.optionConfig.unMatchedEmptyAsNull && beginChar == '"' && buf[fromIndex + 1] == '"') {
                        parseContext.endIndex = fromIndex + 1;
                        return null;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "' , expected '{' ");
                }
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> genericParameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            char beginChar = (char) beginByte;
            switch (beginChar) {
                case '{':
                    return deserializeObject(charSource, buf, fromIndex, genericParameterizedType, instance, parseContext);
                case 'n':
                    return parseNull(buf, fromIndex, parseContext);
                default: {
                    if (parseContext.optionConfig.unMatchedEmptyAsNull && beginChar == '"' && buf[fromIndex + 1] == '"') {
                        parseContext.endIndex = fromIndex + 1;
                        return null;
                    }
                    String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
                    throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "' , expected '{' ");
                }
            }
        }
    }

    /***
     * 12、ANY
     */
    final static class AnyImpl extends JSONTypeDeserializer {
        final MapImpl MAP;
        final CollectionImpl COLLECTION;
        final JSONDefaultParser parser;

        AnyImpl(JSONStore store) {
            this.MAP = store.MAP_DESER;
            this.COLLECTION = store.COLLECTION_DESER;
            this.parser = store.parser;
        }

        @Override
        protected Object valueOf(String value, Class<?> actualType) {
            return value;
        }

        @Override
        boolean validate(CharSource charSource, char[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            switch (beginChar) {
                case '{':
                    try {
                        parseContext.enter();
                        return MAP.validate(charSource, buf, fromIndex, toIndex, endToken, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                case '[':
                    try {
                        parseContext.enter();
                        return COLLECTION.validate(charSource, buf, fromIndex, toIndex, endToken, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                case '\'':
                case '"':
                    CHAR_SEQUENCE.skip(charSource, buf, fromIndex, beginChar, parseContext);
                    break;
                case 'n':
                    parseNull(buf, fromIndex, parseContext);
                    break;
                case 't': {
                    parseTrue(buf, fromIndex, parseContext);
                    break;
                }
                case 'f': {
                    parseFalse(buf, fromIndex, parseContext);
                    break;
                }
                default: {
                    NUMBER_SKIPPER.deserialize(charSource, buf, fromIndex, null, null, endToken, parseContext);
                    break;
                }
            }
            return !parseContext.validateFail;
        }

        @Override
        boolean validate(CharSource charSource, byte[] buf, int fromIndex, int toIndex, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            switch (beginByte) {
                case '{':
                    try {
                        parseContext.enter();
                        return MAP.validate(charSource, buf, fromIndex, toIndex, endToken, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                case '[':
                    try {
                        parseContext.enter();
                        return COLLECTION.validate(charSource, buf, fromIndex, toIndex, endToken, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                case '\'':
                case '"':
                    CHAR_SEQUENCE.skip(charSource, buf, fromIndex, beginByte, parseContext);
                    break;
                case 'n':
                    parseNull(buf, fromIndex, parseContext);
                    break;
                case 't': {
                    parseTrue(buf, fromIndex, parseContext);
                    break;
                }
                case 'f': {
                    parseFalse(buf, fromIndex, parseContext);
                    break;
                }
                default: {
                    NUMBER_SKIPPER.deserialize(charSource, buf, fromIndex, null, null, endToken, parseContext);
                    break;
                }
            }
            return !parseContext.validateFail;
        }

        void skip(CharSource charSource, char[] buf, int fromIndex, int endToken, JSONParseContext parseContext) throws Exception {

            char beginChar = buf[fromIndex];
            switch (beginChar) {
                case '{':
                    try {
                        parseContext.enter();
                        MAP.skip(charSource, buf, fromIndex, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                    break;
                case '[':
                    try {
                        parseContext.enter();
                        COLLECTION.skip(charSource, buf, fromIndex, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                    break;
                case '\'':
                case '"':
                    CHAR_SEQUENCE.skip(charSource, buf, fromIndex, beginChar, parseContext);
                    break;
                case 'n':
                    parseNull(buf, fromIndex, parseContext);
                    break;
                case 't': {
                    parseTrue(buf, fromIndex, parseContext);
                    break;
                }
                case 'f': {
                    parseFalse(buf, fromIndex, parseContext);
                    break;
                }
                default: {
                    NUMBER_SKIPPER.deserialize(charSource, buf, fromIndex, null, null, endToken, parseContext);
                    break;
                }
            }
        }

        void skip(CharSource charSource, byte[] buf, int fromIndex, int endToken, JSONParseContext parseContext) throws Exception {

            byte beginByte = buf[fromIndex];
            switch (beginByte) {
                case '{':
                    try {
                        parseContext.enter();
                        MAP.skip(charSource, buf, fromIndex, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                    break;
                case '[':
                    try {
                        parseContext.enter();
                        COLLECTION.skip(charSource, buf, fromIndex, parseContext);
                    } finally {
                        parseContext.leave();
                    }
                    break;
                case '\'':
                case '"':
                    CHAR_SEQUENCE.skip(charSource, buf, fromIndex, beginByte, parseContext);
                    break;
                case 'n':
                    parseNull(buf, fromIndex, parseContext);
                    break;
                case 't': {
                    parseTrue(buf, fromIndex, parseContext);
                    break;
                }
                case 'f': {
                    parseFalse(buf, fromIndex, parseContext);
                    break;
                }
                default: {
                    NUMBER_SKIPPER.deserialize(charSource, buf, fromIndex, null, null, endToken, parseContext);
                    break;
                }
            }
        }

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {

            char beginChar = buf[fromIndex];
            switch (beginChar) {
                case '{':
                    return parser.parseJSONObject(charSource, buf, fromIndex, parseContext.defaultMap(), parseContext);
                case '[':
                    return parser.parseJSONArray(charSource, buf, fromIndex, parseContext.defaultList(), parseContext);
                case '\'':
                case '"':
                    return CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, beginChar, GenericParameterizedType.StringType, parseContext);
                case 'n':
                    return parseNull(buf, fromIndex, parseContext);
                case 't': {
                    return parseTrue(buf, fromIndex, parseContext);
                }
                case 'f': {
                    return parseFalse(buf, fromIndex, parseContext);
                }
                default: {
                    return NUMBER.deserialize(charSource, buf, fromIndex, parseContext.optionConfig.useBigDecimalAsDefault ? GenericParameterizedType.BigDecimalType : GenericParameterizedType.AnyType, null, endToken, parseContext);
                }
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object instance, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            char beginChar = (char) beginByte;
            switch (beginChar) {
                case '{':
                    return parser.parseJSONObject(charSource, buf, fromIndex, parseContext.defaultMap(), parseContext);
                case '[':
                    return parser.parseJSONArray(charSource, buf, fromIndex, parseContext.defaultList(), parseContext);
                case '\'':
                case '"':
                    return CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, beginByte, GenericParameterizedType.StringType, parseContext);
                case 'n':
                    return parseNull(buf, fromIndex, parseContext);
                case 't': {
                    return parseTrue(buf, fromIndex, parseContext);
                }
                case 'f': {
                    return parseFalse(buf, fromIndex, parseContext);
                }
                default: {
                    return NUMBER.deserialize(null, buf, fromIndex, GenericParameterizedType.AnyType, null, endToken, parseContext);
                }
            }
        }

        @Override
        protected <T> GenericParameterizedType<?> getGenericParameterizedType(Class<T> actualType) {
            return GenericParameterizedType.AnyType;
        }

        // ANY Skipper
        final static class Skipper extends JSONTypeDeserializer {
            @Override
            protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
                ANY.skip(charSource, buf, fromIndex, endToken, parseContext);
                return null;
            }

            @Override
            protected Object deserialize(CharSource charSource, byte[] bytes, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
                ANY.skip(charSource, bytes, fromIndex, endToken, parseContext);
                return null;
            }
        }
    }

    /**
     * read first field if key is '@C' and value as the implClass
     */
    protected static final String parseObjectClassName(CharSource charSource, char[] buf, int fromIndex, JSONParseContext parseContext) throws Exception {
        char ch;
        for (int i = fromIndex + 1; /*i < toIndex*/ ; ++i) {
            while ((ch = buf[i]) <= ' ') {
                ++i;
            }
            if (parseContext.optionConfig.allowComment) {
                if (ch == '/') {
                    ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                }
            }
            boolean matched = false;
            if (ch == '"') {
                if (buf[++i] == '@' && buf[++i] == 'c' && buf[++i] == '"') {
                    matched = true;
                    ++i;
                }
            } else {
                if (ch == '}') {
                    return null;
                }
                if (ch == '\'') {
                    if (buf[++i] == '@' && buf[++i] == 'c' && buf[++i] == '\'') {
                        matched = true;
                        ++i;
                    }
                } else {
                    if (parseContext.optionConfig.allowUnquotedFieldNames) {
                        char atChar = buf[i++];
                        char cChar = buf[i++];
                        while ((ch = buf[i]) <= ' ') {
                            ++i;
                        }
                        if (atChar == '@' && cChar == 'c' && ch == ':') {
                            matched = true;
                        }
                    }
                }
            }
            if (!matched) {
                return null;
            }
            while ((ch = buf[i]) <= ' ') {
                ++i;
            }
            if (parseContext.optionConfig.allowComment) {
                if (ch == '/') {
                    ch = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                }
            }
            if (ch == ':') {
                while ((ch = buf[++i]) <= ' ') ;
                if (parseContext.optionConfig.allowComment) {
                    if (ch == '/') {
                        i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext);
                    }
                }
                Object value = ANY.deserialize(charSource, buf, i, null, null, '}', parseContext);
                if (value instanceof String) {
                    return ((String) value).trim();
                } else {
                    return null;
                }
            } else {
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', token ':' is expected.");
            }
        }
    }

    /**
     * read first field if key is '@C' and value as the implClass
     */
    protected static final String parseObjectClassName(CharSource charSource, byte[] buf, int fromIndex, JSONParseContext parseContext) throws Exception {
        byte b;
        for (int i = fromIndex + 1; /*i < toIndex*/ ; ++i) {
            while ((b = buf[i]) <= ' ') {
                ++i;
            }
            if (parseContext.optionConfig.allowComment) {
                if (b == '/') {
                    b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                }
            }
            boolean matched = false;
            if (b == '"') {
                if (buf[++i] == '@' && buf[++i] == 'c' && buf[++i] == '"') {
                    matched = true;
                    ++i;
                }
            } else {
                if (b == '}') {
                    return null;
                }
                if (b == '\'') {
                    if (buf[++i] == '@' && buf[++i] == 'c' && buf[++i] == '\'') {
                        matched = true;
                        ++i;
                    }
                } else {
                    if (parseContext.optionConfig.allowUnquotedFieldNames) {
                        byte atChar = buf[i++];
                        byte cChar = buf[i++];
                        while ((b = buf[i]) <= ' ') {
                            ++i;
                        }
                        if (atChar == '@' && cChar == 'c' && b == ':') {
                            matched = true;
                        }
                    }
                }
            }
            if (!matched) {
                return null;
            }
            while ((b = buf[i]) <= ' ') {
                ++i;
            }
            if (parseContext.optionConfig.allowComment) {
                if (b == '/') {
                    b = buf[i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext)];
                }
            }
            if (b == ':') {
                while ((b = buf[++i]) <= ' ') ;
                if (parseContext.optionConfig.allowComment) {
                    if (b == '/') {
                        i = JSONGeneral.clearCommentAndWhiteSpaces(buf, i + 1, parseContext);
                    }
                }
                Object value = ANY.deserialize(charSource, buf, i, null, null, JSONGeneral.END_OBJECT, parseContext);
                if (value instanceof String) {
                    return ((String) value).trim();
                } else {
                    return null;
                }
            } else {
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', token ':' is expected.");
            }
        }
    }

    protected final static Class<?> getClassByName(String className) throws ClassNotFoundException {
        Class<?> cls = CLASS_NAME_MAPPING.get(className);
        if (cls != null) return cls;
        CLASS_NAME_MAPPING.put(className, cls = Class.forName(className));
        return cls;
    }

    // 属性声明为java.io.Serializable类型的反序列化处理使用ANY代理
    final static class SerializableImpl extends JSONTypeDeserializer {
        @Override
        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            Object value = ANY.deserialize(charSource, buf, fromIndex, parameterizedType, defaultValue, endToken, parseContext);
            if (value instanceof Serializable) {
                return value;
            }
            return null;
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            Object value = ANY.deserialize(charSource, buf, fromIndex, parameterizedType, defaultValue, endToken, parseContext);
            if (value instanceof Serializable) {
                return value;
            }
            return null;
        }
    }

    // NonInstance类型处理写了类名的json字符串反序列化
    final static class NonInstanceImpl extends JSONTypeDeserializer {
        final JSONStore store;
        final Class<?> baseClass;

        NonInstanceImpl(JSONStore store, Class<?> baseClass) {
            this.store = store;
            this.baseClass = baseClass;
        }

        boolean isAvailableImpl(Class<?> cls) {
            return baseClass.isAssignableFrom(cls) && ReflectConsts.getClassCategory(cls) == ReflectConsts.ClassCategory.ObjectCategory;
        }

        JSONTypeDeserializer getJSONTypeDeserializer(String className) {
            if (className != null) {
                try {
                    Class<?> cls = getClassByName(className);
                    // check if isAssignableFrom cls
                    if (isAvailableImpl(cls)) {
                        return store.getTypeDeserializer(cls);
                    }
                } catch (Throwable throwable) {
                    throw throwable instanceof RuntimeException ? (RuntimeException) throwable : new JSONException(throwable.getMessage(), throwable);
                }
            }
            return null;
        }

        @Override
        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            String className = parseObjectClassName(charSource, buf, fromIndex, parseContext);
            JSONPojoDeserializer deserializer = (JSONPojoDeserializer) getJSONTypeDeserializer(className);
            if (deserializer == null) {
                ANY.skip(charSource, buf, fromIndex, endToken, parseContext);
                return null;
            }
            int i = parseContext.endIndex;
            char ch;
            while ((ch = buf[++i]) <= ' ') ;
            if (ch == ',') {
                return deserializer.deserializePojo(charSource, buf, i, parameterizedType, defaultValue, parseContext);
            } else if (ch == '}') {
                parseContext.endIndex = i;
                return deserializer.pojo(deserializer.createPojo());
            } else {
                String errorContextTextAt = JSONGeneral.createErrorContextText(buf, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + ch + "', expected ',' or '}'");
            }
//            return deserializer.deserializePojo(charSource, buf, parseContext.endIndex, toIndex, parameterizedType, defaultValue, endToken, parseContext);
        }

        @Override
        protected Object deserialize(CharSource charSource, byte[] bytes, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            String className = parseObjectClassName(charSource, bytes, fromIndex, parseContext);
            JSONPojoDeserializer deserializer = (JSONPojoDeserializer) getJSONTypeDeserializer(className);
            if (deserializer == null) {
                ANY.skip(charSource, bytes, fromIndex, endToken, parseContext);
                return null;
            }

            int i = parseContext.endIndex;
            byte b;
            while ((b = bytes[++i]) <= ' ') ;
            if (b == ',') {
                return deserializer.deserializePojo(charSource, bytes, i, parameterizedType, defaultValue, parseContext);
            } else if (b == '}') {
                parseContext.endIndex = i;
                return deserializer.pojo(deserializer.createPojo());
            } else {
                String errorContextTextAt = JSONGeneral.createErrorContextText(bytes, i);
                throw new JSONException("Syntax error, at pos " + i + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) b + "', expected ',' or '}'");
            }
            // return deserializer.deserializePojo(charSource, bytes, fromIndex, toIndex, parameterizedType, defaultValue, endToken, parseContext);
        }
    }

    /**
     * 反序列化null
     */
    protected final static Object parseNull(byte[] bytes, final int fromIndex, JSONParseContext parseContext) {
        if (JSONMemoryHandle.getInt(bytes, fromIndex) == JSONGeneral.NULL_INT/*bytes[fromIndex + 1] == 'u' && bytes[fromIndex + 2] == 'l' && bytes[endIndex] == 'l'*/) {
            parseContext.endIndex = fromIndex + 3;
            return null;
        }
        if (parseContext.validate) {
            parseContext.validateFail = true;
            return null;
        }
        throw new JSONException("Syntax error, at pos " + fromIndex + ", expected 'null' because it starts with 'n', but found text '" + new String(bytes, fromIndex, Math.min(bytes.length - fromIndex + 1, 4)) + "'");
    }

    /**
     * 反序列化null
     */
    protected final static Object parseNull(char[] buf, final int fromIndex, JSONParseContext parseContext) {
        if (JSONMemoryHandle.JSON_ENDIAN.getLong(buf, fromIndex) == JSONGeneral.NULL_LONG) {
            parseContext.endIndex = fromIndex + 3;
            return null;
        }
        if (parseContext.validate) {
            parseContext.validateFail = true;
            return null;
        }
        throw new JSONException("Syntax error, at pos " + fromIndex + ", expected 'null' because it starts with 'n', but found text '" + new String(buf, fromIndex, Math.min(buf.length - fromIndex + 1, 4)) + "'");
    }

    protected static final boolean parseTrue(char[] buf, final int fromIndex, JSONParseContext parseContext) {
        if (JSONMemoryHandle.JSON_ENDIAN.getLong(buf, fromIndex) == JSONGeneral.TRUE_LONG) {
            parseContext.endIndex = fromIndex + 3;
            return true;
        }
        if (parseContext.validate) {
            parseContext.validateFail = true;
            return false;
        }
        int len = Math.min(buf.length - fromIndex + 1, 4);
        throw new JSONException("Syntax error, at pos " + fromIndex + ", expected 'true' because it starts with 't', but found text '" + new String(buf, fromIndex, len) + "'");
    }

    protected static final boolean parseFalse(char[] buf, final int fromIndex, JSONParseContext parseContext) {
        if (JSONMemoryHandle.JSON_ENDIAN.getLong(buf, fromIndex + 1) == JSONGeneral.ALSE_LONG) {
            parseContext.endIndex = fromIndex + 4;
            return false;
        }
        if (parseContext.validate) {
            parseContext.validateFail = true;
            return false;
        }
        int len = Math.min(buf.length - fromIndex + 1, 5);
        throw new JSONException("Syntax error, at pos " + fromIndex + ", expected 'false' because it starts with 'f', but found text '" + new String(buf, fromIndex, len) + "'");
    }

    protected final static boolean parseTrue(byte[] bytes, final int fromIndex, JSONParseContext parseContext) {
        if (JSONMemoryHandle.getInt(bytes, fromIndex) == JSONGeneral.TRUE_INT) {
            parseContext.endIndex = fromIndex + 3;
            return true;
        }
        if (parseContext.validate) {
            parseContext.validateFail = true;
            return false;
        }
        int len = Math.min(bytes.length - fromIndex + 1, 4);
        throw new JSONException("Syntax error, at pos " + fromIndex + ", expected 'true' because it starts with 't', but found text '" + new String(bytes, fromIndex, len) + "'");
    }

    protected final static boolean parseFalse(byte[] bytes, final int fromIndex, JSONParseContext parseContext) {
        if (JSONMemoryHandle.getInt(bytes, fromIndex + 1) == JSONGeneral.ALSE_INT) {
            parseContext.endIndex = fromIndex + 4;
            return false;
        }
        if (parseContext.validate) {
            parseContext.validateFail = true;
            return false;
        }
        int len = Math.min(bytes.length - fromIndex + 1, 5);
        throw new JSONException("Syntax error, at pos " + fromIndex + ", expected 'false' because it starts with 'f', but found text '" + new String(bytes, fromIndex, len) + "'");
    }

    static String parseMapKey(byte[] bytes, int from, char endCh, JSONParseContext parseContext) {
        int beginIndex = from + 1;
        byte b;
        int i = beginIndex;
        int len;
        JSONCharArrayWriter writer = null;
        boolean escape = false;
        for (; ; ) {
            while ((b = bytes[i]) != '\\' && b != endCh) {
                ++i;
            }
            // b is \\ or "
            if (b == '\\') {
                if (writer == null) {
                    writer = JSONGeneral.getContextWriter(parseContext);
                }
                escape = true;
                if (i > beginIndex) {
                    writer.writeBytes(bytes, beginIndex, i - beginIndex);
                }
                i = beginIndex = JSONGeneral.escapeNextBytes(bytes, bytes[i + 1], i, writer, parseContext);
            } else {
                parseContext.endIndex = i;
                len = i - beginIndex;
                if (escape) {
                    writer.writeBytes(bytes, beginIndex, len);
                    return writer.toString();
                } else {
                    return len == 0 ? "" : new String(bytes, beginIndex, len);
                }
            }
        }
    }

    final static String parseMapKeyByCache(byte[] bytes, int from, char endCh, JSONParseContext parseContext) {
        byte b;
        int beginIndex = from + 1;
        int len;
        JSONCharArrayWriter writer = null;
        if (!parseContext.escape) {
            int i = from;
            long hashValue = JSONGeneral.ESCAPE_BACKSLASH;
            byte b1;
            if ((b = bytes[++i]) != endCh && (b1 = bytes[++i]) != endCh) {
                hashValue = (hashValue << 16) | (b << 8) | b1;
                if ((b = bytes[++i]) != endCh && (b1 = bytes[++i]) != endCh) {
                    hashValue = (hashValue << 16) | (b << 8) | b1;
                    while ((b = bytes[++i]) != endCh && (b1 = bytes[++i]) != endCh) {
                        hashValue = (hashValue << 16) | (b << 8) | b1;
                    }
                }
            }
            if (b != endCh) {
                hashValue = hashValue << 8 | b;
            }
            parseContext.endIndex = i;
            len = i - beginIndex;
            if (len <= 8) {
                return parseContext.getCacheEightBytesKey(bytes, beginIndex, len, hashValue);
            }
            return parseContext.getCacheKey(bytes, beginIndex, len, hashValue);
        } else {
            int i = beginIndex;
            boolean escape = false;
            for (; ; ) {
                // Setting to ESCAPE can solve interference
                long hashValue = JSONGeneral.ESCAPE_BACKSLASH;
                while ((b = bytes[i]) != '\\' && b != endCh) {
                    hashValue = hashValue << 8 | b;
                    ++i;
                }
                // ch is \\ or "
                if (b == '\\') {
                    if (writer == null) {
                        writer = JSONGeneral.getContextWriter(parseContext);
                    }
                    escape = true;
                    if (i > beginIndex) {
                        writer.writeBytes(bytes, beginIndex, i - beginIndex);
                    }
                    i = beginIndex = JSONGeneral.escapeNextBytes(bytes, bytes[i + 1], i, writer, parseContext);
                } else {
                    parseContext.endIndex = i;
                    len = i - beginIndex;
                    if (escape) {
                        writer.writeBytes(bytes, beginIndex, len);
                        return writer.toString();
                    } else {
                        if (len <= 8) {
                            return parseContext.getCacheEightBytesKey(bytes, beginIndex, len, hashValue);
                        }
                        return parseContext.getCacheKey(bytes, beginIndex, len, hashValue);
                    }
                }
            }
        }
    }

    final static int skipWhiteSpacesOrComment(byte[] buf, int offset, final boolean allowComment, JSONParseContext parseContext) {
        if (JSONGeneral.isWhiteSpace(buf[++offset])) {
            offset = JSONGeneral.skipWhiteSpaces(buf, offset + 1);
        }
        if (allowComment) {
            if (buf[offset] == '/') {
                offset = JSONGeneral.clearCommentAndWhiteSpaces(buf, offset + 1, parseContext);
            }
        }
        return offset;
    }

    final static int skipWhiteSpacesOrComment(byte[] buf, int offset, int expected, final boolean allowComment, JSONParseContext parseContext) {
        int c;
        if (JSONGeneral.isWhiteSpace(c = buf[++offset])) {
            offset = JSONGeneral.skipWhiteSpaces(buf, offset + 1);
        }
        if (allowComment) {
            if (c == '/') {
                c = buf[offset = JSONGeneral.clearCommentAndWhiteSpaces(buf, offset + 1, parseContext)];
            }
        }
        if (c != expected) {
            JSONGeneral.throwUnexpectedException(buf, offset, c, (char) expected);
            return 0;
        }
        if (JSONGeneral.isWhiteSpace(buf[++offset])) {
            offset = JSONGeneral.skipWhiteSpaces(buf, offset + 1);
        }
        if (allowComment) {
            if (buf[offset] == '/') {
                offset = JSONGeneral.clearCommentAndWhiteSpaces(buf, offset + 1, parseContext);
            }
        }
        return offset;
    }

    final static int skipWhiteSpacesOrComment(char[] buf, int offset, final boolean allowComment, JSONParseContext parseContext) {
        if (buf[++offset] <= ' ') {
            offset = JSONGeneral.skipWhiteSpaces(buf, offset + 1);
        }
        if (allowComment) {
            if (buf[offset] == '/') {
                offset = JSONGeneral.clearCommentAndWhiteSpaces(buf, offset + 1, parseContext);
            }
        }
        return offset;
    }

    static abstract class FromStringImpl extends JSONTypeDeserializer {

        public abstract Object of(String value) throws Exception;

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            char beginChar = buf[fromIndex];
            if (beginChar == '"' || beginChar == '\'') {
                String value = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, beginChar, GenericParameterizedType.StringType, parseContext);
                try {
                    return of(value);
                } catch (Throwable throwable) {
                    throw new JSONException("Syntax error, at pos " + parseContext.endIndex + ", context text by '" + JSONGeneral.createErrorContextText(buf, fromIndex) + "',  " + "', expected '" + value);
                }
            }
            if (beginChar == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            }
            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
            throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + beginChar + "', expected '\"' ");
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            byte beginByte = buf[fromIndex];
            if (beginByte == '"' || beginByte == '\'') {
                String value = (String) CHAR_SEQUENCE_STRING.deserializeString(charSource, buf, fromIndex, beginByte, GenericParameterizedType.StringType, parseContext);
                try {
                    return of(value);
                } catch (Throwable throwable) {
                    throw new JSONException("Syntax error, at pos " + parseContext.endIndex + ", context text by '" + JSONGeneral.createErrorContextText(buf, fromIndex) + "',  " + "', text '" + value + "' cannot be converted as " + parameterizedType.getActualType());
                }
            }
            if (beginByte == 'n') {
                return parseNull(buf, fromIndex, parseContext);
            }
            String errorContextTextAt = JSONGeneral.createErrorContextText(buf, fromIndex);
            throw new JSONException("Syntax error, at pos " + fromIndex + ", context text by '" + errorContextTextAt + "', unexpected '" + (char) beginByte + "', expected '\"' ");
        }
    }

    static abstract class FromIntegerImpl extends JSONTypeDeserializer {

        public abstract Object of(Integer value) throws Exception;

        protected Object deserialize(CharSource charSource, char[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            Integer value = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, fromIndex, GenericParameterizedType.IntWrapType, null, endToken, parseContext);
            try {
                return of(value);
            } catch (Throwable throwable) {
                throw new JSONException("Syntax error, at pos " + parseContext.endIndex + ", context text by '" + JSONGeneral.createErrorContextText(buf, fromIndex) + "',  " + value + " cannot be converted as " + parameterizedType.getActualType());
            }
        }

        protected Object deserialize(CharSource charSource, byte[] buf, int fromIndex, GenericParameterizedType<?> parameterizedType, Object defaultValue, int endToken, JSONParseContext parseContext) throws Exception {
            Integer value = (Integer) NUMBER_INTEGER.deserialize(charSource, buf, fromIndex, GenericParameterizedType.IntWrapType, null, endToken, parseContext);
            try {
                return of(value);
            } catch (Throwable throwable) {
                throw new JSONException("Syntax error, at pos " + parseContext.endIndex + ", context text by '" + JSONGeneral.createErrorContextText(buf, fromIndex) + "',  " + value + " cannot be converted as " + parameterizedType.getActualType());
            }
        }
    }
}
