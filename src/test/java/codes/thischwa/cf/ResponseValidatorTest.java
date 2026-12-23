package codes.thischwa.cf;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import codes.thischwa.cf.model.AbstractResponse;
import codes.thischwa.cf.model.RecordMultipleResponse;
import codes.thischwa.cf.model.RecordSingleResponse;
import codes.thischwa.cf.model.ResponseResultInfo;
import codes.thischwa.cf.model.ResultInfo;
import codes.thischwa.cf.model.ZoneEntity;
import codes.thischwa.cf.model.ZoneMultipleResponse;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResponseValidatorTest {

  @Mock
  private AbstractResponse mockResponse;

  @Mock
  private ResponseResultInfo mockResultInfo;

  @Mock
  private RecordMultipleResponse mockMultipleResponse;

  @Mock
  private RecordSingleResponse mockSingleResponse;

  private ResponseValidator validator;

  @BeforeEach
  void setUp() {
    validator = new ResponseValidator();
  }

  @Test
  void validateSuccessfulResponse() {
    when(mockResponse.getResponseResultInfo()).thenReturn(mockResultInfo);
    when(mockResultInfo.isSuccess()).thenReturn(true);

    assertDoesNotThrow(() -> validator.validate(mockResponse, false));
  }

  @Test
  void validateFailedResponse() {
    List<ResponseResultInfo.Error> errors = new ArrayList<>();
    ResponseResultInfo.Error error = new ResponseResultInfo.Error(1, "Fehler 1");
    errors.add(error);
    error = new ResponseResultInfo.Error(2, "Fehler 2");
    errors.add(error);

    when(mockResponse.getResponseResultInfo()).thenReturn(mockResultInfo);
    when(mockResultInfo.isSuccess()).thenReturn(false);
    when(mockResultInfo.getErrors()).thenReturn(errors);

    CloudflareApiException exception = assertThrows(CloudflareApiException.class,
        () -> validator.validate(mockResponse, false));
    assertTrue(exception.getMessage().contains("Fehler 1"));
    assertTrue(exception.getMessage().contains("Fehler 2"));
  }

  @Test
  void validateSingleResultExpectedButMultipleFound() {
    when(mockMultipleResponse.getResponseResultInfo()).thenReturn(mockResultInfo);
    when(mockResultInfo.isSuccess()).thenReturn(true);
    when(mockMultipleResponse.getResultInfo()).thenReturn(new ResultInfo(2));

    CloudflareApiException exception = assertThrows(CloudflareApiException.class,
        () -> validator.validate(mockMultipleResponse, true));
    assertTrue(exception.getMessage().contains("Unexpected result count: 2"));
  }

  @Test
  void validateEmptyMultipleResult() {
    when(mockMultipleResponse.getResponseResultInfo()).thenReturn(mockResultInfo);
    when(mockResultInfo.isSuccess()).thenReturn(true);
    when(mockMultipleResponse.getResultInfo()).thenReturn(new ResultInfo(0));

    assertDoesNotThrow(() -> validator.validate(mockMultipleResponse, false));
    assertDoesNotThrow(() -> validator.validate(mockMultipleResponse, true));
  }

  @Test
  void validateSingleResponseWithoutResultIsValid() {
    when(mockSingleResponse.getResponseResultInfo()).thenReturn(mockResultInfo);
    when(mockResultInfo.isSuccess()).thenReturn(true);

    assertDoesNotThrow(() -> validator.validate(mockSingleResponse, false));
  }

  private static ZoneMultipleResponse zoneResponse(int count) {
    ZoneMultipleResponse resp = new ZoneMultipleResponse();
    ResponseResultInfo info = new ResponseResultInfo();
    info.setSuccess(true);
    resp.setResponseResultInfo(info);
    List<ZoneEntity> zones = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      zones.add(new ZoneEntity());
    }
    resp.setResult(zones);
    return resp;
  }

  @Test
  void validateZoneResponseEmpty() {
    ZoneMultipleResponse resp = zoneResponse(0);
    resp.setResultInfo(new ResultInfo(0));
    assertDoesNotThrow(() -> validator.validate(resp, true));
  }

  @Test
  void validateZoneResponseMultipleWhenSingleExpected() {
    ZoneMultipleResponse resp = zoneResponse(2);
    resp.setResultInfo(new ResultInfo(2));
    CloudflareApiException exception = assertThrows(CloudflareApiException.class,
        () -> validator.validate(resp, true));
    assertTrue(exception.getMessage().contains("Unexpected result count: 2"));
  }

  @Test
  void validateMultipleResponseWithoutResultInfoFallsBackToResultSize() {
    // no result_info -> count is derived from the result list
    assertDoesNotThrow(() -> validator.validate(zoneResponse(0), false));
    assertThrows(CloudflareApiException.class,
        () -> validator.validate(zoneResponse(2), true));
    assertDoesNotThrow(() -> validator.validate(zoneResponse(1), true));
  }
}
