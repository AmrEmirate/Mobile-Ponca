<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Firebase\JWT\JWT;
use Firebase\JWT\Key;
use App\Models\User;

class JwtAuth
{
    /**
     * Handle an incoming request.
     * Validates Bearer JWT token and attaches user to request.
     */
    public function handle(Request $request, Closure $next)
    {
        $authHeader = $request->header('Authorization');

        if (!$authHeader || !str_starts_with($authHeader, 'Bearer ')) {
            return response()->json(['error' => 'Token otorisasi tidak ditemukan'], 401);
        }

        $token = substr($authHeader, 7);

        try {
            $secret = config('services.jwt.secret') ?: 'YOUR_SUPER_SECRET_JWT_KEY_PONCA_2026';
            $decoded = JWT::decode($token, new Key($secret, 'HS256'));

            if (!isset($decoded->id) || !isset($decoded->role)) {
                return response()->json(['error' => 'Payload token otorisasi tidak valid'], 401);
            }

            // Attach decoded user info to request
            $request->merge([
                'jwt_user' => (array) $decoded,
            ]);

            // Also set as a property for easy access
            $request->attributes->set('user', (object) [
                'id' => $decoded->id,
                'nik' => $decoded->nik ?? null,
                'role' => $decoded->role,
            ]);

            return $next($request);
        } catch (\Exception $e) {
            return response()->json(['error' => 'Token otorisasi tidak valid atau kedaluwarsa'], 401);
        }
    }
}
