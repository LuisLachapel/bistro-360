import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '@/features/auth/context';
import { Input, Button } from '@/features/common/components/ui';
import { MailIcon, LockIcon, EyeIcon, EyeOffIcon } from '@/features/common/components/ui/Icon';

const loginSchema = z.object({
  email: z.string().email('Email inválido').min(1, 'Requerido'),
  password: z.string().min(8, 'Mínimo 8 caracteres').max(100),
});

type LoginFormData = z.infer<typeof loginSchema>;

/**
 * Determina la ruta de redirect tras login basado en roles del usuario.
 * ADMIN/MANAGER → admin; WAITER/HOST → staff.
 */
function getRedirectPath(roles: string[]): string {
  if (roles.includes('ADMIN') || roles.includes('MANAGER')) {
    return '/admin/dashboard';
  }
  if (roles.includes('WAITER') || roles.includes('HOST')) {
    return '/staff/shift-reservations';
  }
  return '/';
}

export function Login() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { login, state } = useAuth();
  const [showPassword, setShowPassword] = useState(false);

  const form = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  });

  // Redirigir cuando el login se completa (estado actualizado tras re-render)
  useEffect(() => {
    if (state.isAuthenticated && state.user) {
      const redirectParam = searchParams.get('redirect');
      const target = redirectParam
        ? decodeURIComponent(redirectParam)
        : getRedirectPath(state.user.roles);
      navigate(target, { replace: true });
    }
  }, [state.isAuthenticated, state.user, navigate, searchParams]);

  const onSubmit = async (data: LoginFormData) => {
    try {
      await login(data.email, data.password);
      // El useEffect de arriba maneja el redirect cuando el estado se actualiza
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'Credenciales inválidas';
      form.setError('root', { message });
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-neutral-cream p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <h1 className="text-display font-display text-primary">Bistro 360</h1>
          <p className="text-body-md text-neutral-muted mt-2">Iniciar sesión</p>
        </div>

        <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-4" noValidate>
          <Input
            label="Email"
            type="email"
            placeholder="admin@bistro360.local"
            leftIcon={<MailIcon />}
            {...form.register('email')}
            error={form.formState.errors.email?.message}
            disabled={form.formState.isSubmitting}
          />

          <Input
            label="Contraseña"
            type={showPassword ? 'text' : 'password'}
            placeholder="••••••••"
            leftIcon={<LockIcon />}
            rightIcon={showPassword ? <EyeOffIcon onClick={() => setShowPassword(false)} /> : <EyeIcon onClick={() => setShowPassword(true)} />}
            {...form.register('password')}
            error={form.formState.errors.password?.message}
            disabled={form.formState.isSubmitting}
          />

          {form.formState.errors.root && (
            <div className="p-3 rounded-md bg-error-container text-error text-body-sm" role="alert">
              {form.formState.errors.root.message}
            </div>
          )}

          <Button
            type="submit"
            className="w-full"
            size="lg"
            variant="primary"
            loading={form.formState.isSubmitting}
          >
            Iniciar sesión
          </Button>
        </form>
      </div>
    </div>
  );
}