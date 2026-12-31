import { HttpInterceptorFn } from '@angular/common/http';

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const token = typeof localStorage !== 'undefined' ? localStorage.getItem('matrixova_access_token') : null;
  const activeOrgId = typeof localStorage !== 'undefined' ? localStorage.getItem('matrixova_active_org_id') : null;

  let headers = req.headers;
  if (token) {
    headers = headers.set('Authorization', `Bearer ${token}`);
  }
  if (activeOrgId) {
    headers = headers.set('X-Organization-Id', activeOrgId);
  }

  const cloned = req.clone({ headers });
  return next(cloned);
};
