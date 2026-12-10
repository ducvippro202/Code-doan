import { getApiErrorMessage } from './axiosClient';

describe('getApiErrorMessage', () => {
  it('returns backend JSON message when available', () => {
    const err = {
      response: { status: 400, data: { message: 'Vị trí đã đủ chỉ tiêu' } },
      message: 'Request failed with status code 400',
    };
    expect(getApiErrorMessage(err)).toBe('Vị trí đã đủ chỉ tiêu');
  });

  it('returns clear Vietnamese message when Vite proxy returns empty 500 or 502/503', () => {
    const proxy500 = {
      response: { status: 500, data: '' },
      message: 'Request failed with status code 500',
    };
    const proxy502 = {
      response: { status: 502, data: 'Bad Gateway' },
      message: 'Request failed with status code 502',
    };
    expect(getApiErrorMessage(proxy500)).toContain('Không thể kết nối tới máy chủ Backend');
    expect(getApiErrorMessage(proxy500)).not.toContain('Request failed');
    expect(getApiErrorMessage(proxy502)).toContain('HTTP 502');
    expect(getApiErrorMessage(proxy502)).not.toContain('Request failed');
  });

  it('translates timeout, network failure, 403, and 429 into Vietnamese', () => {
    expect(getApiErrorMessage({ code: 'ECONNABORTED' })).toContain('quá thời gian chờ');
    expect(getApiErrorMessage({ code: 'ERR_NETWORK' })).toContain('localhost:8080');
    expect(getApiErrorMessage({ response: { status: 403, data: {} } })).toContain('không có quyền');
    expect(getApiErrorMessage({ response: { status: 429, data: {} } })).toContain('quá nhiều lần');
  });
});
