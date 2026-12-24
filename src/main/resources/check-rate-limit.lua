-- THE TOKEN BUCKET ALGORITHM IS HERE.
-- Decides if an app may make one more call right now.
--
-- Why Lua, and not Java? Redis runs this whole file in one go, without letting any other
-- call in between. In Java, two calls could both read "1 call left" and both use it.
-- Who runs it? RateLimiter.java sends it to Redis before every AI call.
--
-- KEYS[1] = where this app's count is kept, for example rate-limit:<app id>
-- ARGV[1] = maxCalls: the most calls an app can have saved up (the size of the bucket)
-- ARGV[2] = millisPerNewCall: how long until the app gets one more call (the refill speed)
--
-- Returns 0 if the call is allowed, or how many milliseconds to wait.

local maxCalls = tonumber(ARGV[1])
local millisPerNewCall = tonumber(ARGV[2])

-- 1. Read the time from Redis, so every copy of Nexus uses the same clock
local time = redis.call('TIME')
local now = time[1] * 1000 + math.floor(time[2] / 1000)

-- 2. Read how many calls this app had left, and when we last checked.
--    A new app has nothing saved yet, so it starts with maxCalls
local saved = redis.call('HMGET', KEYS[1], 'callsLeft', 'lastChecked')
local callsLeft = tonumber(saved[1]) or maxCalls
local lastChecked = tonumber(saved[2]) or now

-- 3. Add the calls earned since then, but never more than maxCalls.
--    Example: 18 seconds passed and a new call takes 6 seconds, so add 3
local newCalls = (now - lastChecked) / millisPerNewCall
callsLeft = math.min(maxCalls, callsLeft + newCalls)

-- 4. Use one call, or work out how long to wait
local millisToWait = 0
if callsLeft >= 1 then
  callsLeft = callsLeft - 1
else
  millisToWait = math.ceil((1 - callsLeft) * millisPerNewCall)
end

-- 5. Save it for next time. Redis removes it once the app would be back to maxCalls
redis.call('HSET', KEYS[1], 'callsLeft', tostring(callsLeft), 'lastChecked', string.format('%.0f', now))
redis.call('PEXPIRE', KEYS[1], maxCalls * millisPerNewCall)

return millisToWait
