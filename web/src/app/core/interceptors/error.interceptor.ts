import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      console.error(`[Matrixova API Error] ${req.method} ${req.url} -> ${error.status}`, error.error);
      return throwError(() => error);
    })
  );
};
