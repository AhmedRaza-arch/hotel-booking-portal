import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { Problem } from './models';

/** Converts any failed HTTP call into a uniform {@link Problem} so components never parse raw errors. */
export function toProblem(error: unknown): Problem {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return {
        status: 0, code: 'NETWORK_ERROR', fieldErrors: [],
        message: 'We could not reach the booking service. Check that the backend is running and try again.',
      };
    }
    const body = error.error as Partial<Problem> | null;
    if (body && typeof body === 'object' && typeof body.message === 'string') {
      return {
        status: error.status,
        code: body.code ?? 'ERROR',
        message: body.message,
        fieldErrors: Array.isArray(body.fieldErrors) ? body.fieldErrors : [],
      };
    }
    return { status: error.status, code: 'ERROR', fieldErrors: [], message: 'Something went wrong. Please try again.' };
  }
  return { status: -1, code: 'ERROR', fieldErrors: [], message: 'Something went wrong. Please try again.' };
}

export const errorInterceptor: HttpInterceptorFn = (req, next) =>
  next(req).pipe(catchError((error) => throwError(() => toProblem(error))));
