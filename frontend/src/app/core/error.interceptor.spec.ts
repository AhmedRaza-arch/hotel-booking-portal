import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { errorInterceptor } from './error.interceptor';
import { Problem } from './models';

describe('errorInterceptor', () => {
  let http: HttpClient;
  let controller: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(withInterceptors([errorInterceptor])), provideHttpClientTesting()] });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
  });

  function failWith(body: string | object, status: number): Problem {
    let problem!: Problem;
    http.get('/api/x').subscribe({ error: (e: Problem) => (problem = e) });
    controller.expectOne('/api/x').flush(body, { status, statusText: 'err' });
    return problem;
  }

  it('maps the standard API error body to a Problem', () => {
    const p = failWith({ status: 409, code: 'ROOM_UNAVAILABLE', message: 'No rooms', fieldErrors: [] }, 409);
    expect(p).toEqual({ status: 409, code: 'ROOM_UNAVAILABLE', message: 'No rooms', fieldErrors: [] });
  });

  it('keeps field errors for validation failures', () => {
    const p = failWith({ code: 'VALIDATION_ERROR', message: 'Fix', fieldErrors: [{ field: 'customerEmail', message: 'Enter a valid email address' }] }, 400);
    expect(p.fieldErrors[0].field).toBe('customerEmail');
  });

  it('gives a friendly message when the server is unreachable', () => {
    let problem!: Problem;
    http.get('/api/x').subscribe({ error: (e: Problem) => (problem = e) });
    controller.expectOne('/api/x').error(new ProgressEvent('error'), { status: 0 });
    expect(problem.code).toBe('NETWORK_ERROR');
    expect(problem.message).toContain('backend');
  });

  it('never leaks a raw body when the response is not the API format', () => {
    const p = failWith('<html>Bad gateway</html>', 502);
    expect(p.message).toBe('Something went wrong. Please try again.');
  });
});
