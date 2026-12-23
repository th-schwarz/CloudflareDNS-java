package codes.thischwa.cf;

import codes.thischwa.cf.model.AbstractMultipleResponse;
import codes.thischwa.cf.model.AbstractResponse;
import codes.thischwa.cf.model.ResponseResultInfo;
import java.util.stream.Collectors;

/**
 * Validates API responses to ensure compliance with expected conditions, such as response success
 * and result count.
 *
 * <p>This class performs two primary validation tasks:
 * <ul>
 * <li>It checks whether the API response was successful by analyzing the associated response
 * metadata. If the response indicates failure, an exception is thrown with descriptive error
 * messages.
 * <li>It validates the number of results in the API response payload to detect unexpected counts.
 * For {@link AbstractMultipleResponse}, it checks if more than one result was returned when a
 * single result was expected.
 * </ul>
 */
class ResponseValidator {

  void validate(AbstractResponse resp, boolean singleResultExpected) throws CloudflareApiException {
    validateResponseSuccess(resp);
    validateResultCount(resp, singleResultExpected);
  }

  private void validateResponseSuccess(AbstractResponse resp) throws CloudflareApiException {
    ResponseResultInfo resultInfo = resp.getResponseResultInfo();
    if (!resultInfo.isSuccess()) {
      String errors =
          resultInfo.getErrors().stream().map(Object::toString).collect(Collectors.joining(", "));
      throw new CloudflareApiException("Error in response: " + errors);
    }
  }

  private void validateResultCount(AbstractResponse resp, boolean singleResultExpected)
      throws CloudflareApiException {
    if (resp instanceof AbstractMultipleResponse<?> respMulti) {
      validateMultipleResponse(respMulti, singleResultExpected);
    }
  }

  private void validateMultipleResponse(AbstractMultipleResponse<?> response, boolean singleResultExpected)
      throws CloudflareApiException {
    int totalCount = getTotalCount(response);
    if (singleResultExpected && totalCount > 1) {
      throw new CloudflareApiException("Unexpected result count: " + totalCount);
    }
  }

  /**
   * Determines the total count of the results. Falls back to the size of the result list if the
   * response contains no result info.
   */
  private static int getTotalCount(AbstractMultipleResponse<?> response) {
    if (response.getResultInfo() != null) {
      return response.getResultInfo().totalCount();
    }
    return response.getResult() == null ? 0 : response.getResult().size();
  }
}
