package io.garusitell.limitbuycommercebackend.product.dto.request;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.std.NumberDeserializers.IntegerDeserializer;
import com.fasterxml.jackson.databind.deser.std.NumberDeserializers.LongDeserializer;
import java.io.IOException;

public final class ProductImageIntegerDeserializers {

  private ProductImageIntegerDeserializers() {
  }

  public static final class DisplayOrder extends JsonDeserializer<Integer> {

    private static final IntegerDeserializer DELEGATE =
        new IntegerDeserializer(Integer.class, null);

    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
      rejectDecimal(parser, context, Integer.class);
      return DELEGATE.deserialize(parser, context);
    }
  }

  public static final class ImageId extends JsonDeserializer<Long> {

    private static final LongDeserializer DELEGATE = new LongDeserializer(Long.class, null);

    @Override
    public Long deserialize(JsonParser parser, DeserializationContext context) throws IOException {
      rejectDecimal(parser, context, Long.class);
      return DELEGATE.deserialize(parser, context);
    }
  }

  private static void rejectDecimal(
      JsonParser parser, DeserializationContext context, Class<?> targetType
  ) throws IOException {
    if (parser.hasToken(JsonToken.VALUE_NUMBER_FLOAT)) {
      context.reportInputMismatch(targetType, "이미지 ID와 표시 순서는 정수여야 합니다.");
    }
  }
}
